package com.gathin.tvhome;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class LiveWallpaperCatalogTest {
    @Test public void addsNewCollectionWithoutReplacingEditableEntriesOrOrder(){
        LiveWallpaperCatalog.Item custom=new LiveWallpaperCatalog.Item("My title","https://example.com/my.mp4","custom");
        LiveWallpaperCatalog.Item christmas=new LiveWallpaperCatalog.Item("Christmas","https://motionbgs.com/media/1/snow.mp4","M");
        List<LiveWallpaperCatalog.Item> merged=LiveWallpaperCatalog.merge(Arrays.asList(custom),Arrays.asList(christmas));
        assertEquals(2,merged.size());assertSame(custom,merged.get(0));assertSame(christmas,merged.get(1));
    }
    @Test public void repeatedUpgradeDoesNotDuplicateCollectionOrOverwriteCustomTitle(){
        LiveWallpaperCatalog.Item original=new LiveWallpaperCatalog.Item("Custom title","https://motionbgs.com/media/1/snow.mp4","M");
        LiveWallpaperCatalog.Item addition=new LiveWallpaperCatalog.Item("Source title",original.url,"M");
        List<LiveWallpaperCatalog.Item> first=LiveWallpaperCatalog.merge(Arrays.asList(original),Arrays.asList(addition));
        List<LiveWallpaperCatalog.Item> second=LiveWallpaperCatalog.merge(first,Arrays.asList(addition));
        assertEquals(1,second.size());assertSame(original,second.get(0));
        assertTrue(LiveWallpaperCatalog.merge(Collections.emptyList(),Collections.emptyList()).isEmpty());
    }
    @Test public void posterDownloadsOnlyUseTheFixedSmallProviderImageEndpoint(){
        String path="/i/c/480x270/media/7237/christmas-in-night-city.jpg";
        assertTrue(LiveWallpaperThumbnail.valid("https://motionbgs.com"+path));
        assertFalse(LiveWallpaperThumbnail.valid("http://motionbgs.com"+path));
        assertFalse(LiveWallpaperThumbnail.valid("https://motionbgs.com.evil.example"+path));
        assertFalse(LiveWallpaperThumbnail.valid("https://motionbgs.com@evil.example"+path));
        assertFalse(LiveWallpaperThumbnail.valid("https://motionbgs.com/media/7237/full.jpg"));
        assertFalse(LiveWallpaperThumbnail.valid("file:///local.jpg"));
        assertFalse(LiveWallpaperThumbnail.valid(null));
    }
}
