package com.gathin.tvhome;
import android.content.Context;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
/** Editable t/u/s manifest plus additive linked collections; upgrades never replace the user's file. */
final class LiveWallpaperCatalog {
    static final String FILE="live_wallpaper.json";
    static final String MOTIONBGS="motionbgs_christmas.json";
    static final class Item {
        final String title,url,source,thumbnail,page;
        Item(String t,String u,String s){this(t,u,s,"","");}
        Item(String t,String u,String s,String p,String w){title=t;url=u;source=s;thumbnail=p;page=w;}
    }
    static File file(Context c){File dir=c.getExternalFilesDir(null);return new File(dir==null?c.getFilesDir():dir,FILE);}
    static void ensureFile(Context c){File f=file(c);if(f.exists())return;try{File parent=f.getParentFile();if(parent!=null&&!parent.isDirectory()&&!parent.mkdirs())return;try(InputStream in=c.getAssets().open(FILE);OutputStream out=new FileOutputStream(f)){byte[] bytes=new byte[8192];int n;while((n=in.read(bytes))>=0)out.write(bytes,0,n);}}catch(IOException ignored){}}
    static List<Item> load(Context c){ensureFile(c);try{File f=file(c);if(f.length()>0&&f.length()<=512*1024){try(InputStream in=new FileInputStream(f)){List<Item> data=parse(read(in));if(!data.isEmpty())return merge(data,asset(c,MOTIONBGS));}}}catch(IOException|JSONException ignored){}
        return bundled(c);
    }
    static List<Item> bundled(Context c){
        return merge(asset(c,FILE),asset(c,MOTIONBGS));
    }
    private static List<Item> asset(Context c,String name){
        try(InputStream in=c.getAssets().open(name)){return parse(read(in));}catch(IOException|JSONException e){return Collections.emptyList();}
    }
    static List<Item> merge(List<Item> original,List<Item> additions){
        Map<String,Item> items=new LinkedHashMap<>();
        for(Item item:original)if(items.size()<1000)items.putIfAbsent(item.url,item);
        for(Item item:additions)if(items.size()<1000)items.putIfAbsent(item.url,item);
        return new ArrayList<>(items.values());
    }
    private static String read(InputStream in)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] bytes=new byte[8192];int n;while((n=in.read(bytes))>=0){if(out.size()+n>512*1024)throw new IOException("Catalog too large");out.write(bytes,0,n);}return out.toString(StandardCharsets.UTF_8.name());}
    private static List<Item> parse(String text)throws JSONException{JSONArray a=new JSONArray(text);List<Item> list=new ArrayList<>();Set<String> seen=new HashSet<>();for(int i=0;i<a.length()&&list.size()<1000;i++){JSONObject j=a.optJSONObject(i);if(j==null)continue;String url=LiveWallpaperSource.clean(j.optString("u",""));String title=j.optString("t","").trim();if(title.isEmpty()||title.length()>160||!LiveWallpaperSource.valid(url)||!seen.add(url))continue;String poster=j.optString("p","");list.add(new Item(title,url,j.optString("s",""),LiveWallpaperThumbnail.valid(poster)?poster:"",j.optString("w","")));}return list;}
    static String sourceName(String s){switch(s){case "A":return "Apple Aerials";case "Z":return "Amazon";case "M":return "MotionBGs · Weihnachten";case "youtube":return "YouTube";case "custom":return "Eigene";default:return "Community";}}
}
