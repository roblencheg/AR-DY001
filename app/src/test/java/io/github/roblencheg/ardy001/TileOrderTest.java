package io.github.roblencheg.ardy001;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

public final class TileOrderTest {
    @Test public void movesLastVisibleTileToFirstWithoutMovingHiddenSlot() {
        List<String> all = Arrays.asList("youtube", "hidden", "vk", "plex");
        assertEquals(Arrays.asList("plex", "hidden", "youtube", "vk"),
                TileOrder.move(all, Arrays.asList("youtube", "vk", "plex"), 2, 0));
        assertEquals(Arrays.asList("youtube", "hidden", "vk", "plex"), all);
    }

    @Test public void movesFirstVisibleTileToLastWithHiddenTilesAtBothEnds() {
        assertEquals(Arrays.asList("hidden1", "vk", "plex", "youtube", "hidden2"),
                TileOrder.move(Arrays.asList("hidden1", "youtube", "vk", "plex", "hidden2"),
                        Arrays.asList("youtube", "vk", "plex"), 0, 2));
    }
}
