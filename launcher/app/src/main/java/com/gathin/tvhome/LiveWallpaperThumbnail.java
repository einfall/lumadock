package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;

/** Small, bounded poster downloads on gallery workers. No video decoder or periodic requests. */
final class LiveWallpaperThumbnail {
    private static final int MAX_BYTES=512*1024;
    private static final long CACHE_BYTES=8*1024*1024;

    static boolean valid(String url){
        return url!=null&&url.matches("https://motionbgs\\.com/i/c/480x270/media/[0-9]+/[a-zA-Z0-9._-]+\\.(jpg|jpeg|png|webp)");
    }

    static Bitmap load(Context context,String url){
        if(!valid(url)||Thread.currentThread().isInterrupted())return null;
        HttpURLConnection connection=null;
        try{
            File dir=new File(context.getCacheDir(),"catalog-posters");
            File file=new File(dir,hash(url)+".img");
            if(file.isFile()&&file.length()>0&&file.length()<=MAX_BYTES){
                Bitmap cached=decode(Files.readAllBytes(file.toPath()));
                if(cached!=null)return cached;
            }
            connection=(HttpURLConnection)new URL(url).openConnection();
            connection.setConnectTimeout(8000);connection.setReadTimeout(8000);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("User-Agent","LumaDock (Android TV)");
            if(connection.getResponseCode()!=200||connection.getContentLengthLong()>MAX_BYTES)return null;
            byte[] raw;
            try(InputStream input=connection.getInputStream();ByteArrayOutputStream output=new ByteArrayOutputStream()){
                byte[] bytes=new byte[8192];int count;
                while((count=input.read(bytes))!=-1){
                    if(Thread.currentThread().isInterrupted()||output.size()+count>MAX_BYTES)return null;
                    output.write(bytes,0,count);
                }
                raw=output.toByteArray();
            }
            Bitmap bitmap=decode(raw);
            if(bitmap!=null){
                try{
                    if(dir.isDirectory()||dir.mkdirs()){
                        try(FileOutputStream output=new FileOutputStream(file)){output.write(raw);}
                        trim(dir);
                    }
                }catch(IOException ignored){/* A full cache must not hide a valid preview. */}
            }
            return bitmap;
        }catch(Exception|OutOfMemoryError ignored){return null;}
        finally{if(connection!=null)connection.disconnect();}
    }

    private static Bitmap decode(byte[] raw){
        BitmapFactory.Options options=new BitmapFactory.Options();options.inJustDecodeBounds=true;
        BitmapFactory.decodeByteArray(raw,0,raw.length,options);
        if(options.outWidth<=0||options.outHeight<=0||options.outWidth>16384||options.outHeight>16384)return null;
        options.inSampleSize=1;
        while(options.outWidth/options.inSampleSize>480||options.outHeight/options.inSampleSize>270)options.inSampleSize*=2;
        options.inJustDecodeBounds=false;options.inPreferredConfig=Bitmap.Config.RGB_565;
        return BitmapFactory.decodeByteArray(raw,0,raw.length,options);
    }

    private static String hash(String url)throws Exception{
        StringBuilder text=new StringBuilder();
        for(byte value:MessageDigest.getInstance("SHA-256").digest(url.getBytes(StandardCharsets.UTF_8)))text.append(String.format(Locale.ROOT,"%02x",value));
        return text.toString();
    }

    private static void trim(File dir){
        File[] files=dir.listFiles();if(files==null)return;
        long bytes=0;for(File file:files)bytes+=file.length();
        if(bytes<=CACHE_BYTES)return;
        Arrays.sort(files,Comparator.comparingLong(File::lastModified));
        for(File file:files){long length=file.length();if(file.delete())bytes-=length;if(bytes<=CACHE_BYTES)break;}
    }
}
