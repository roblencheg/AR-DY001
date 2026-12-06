package io.github.roblencheg.ardy001;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class TileOrder {
    private TileOrder() {}

    static List<String> move(List<String> all, List<String> visible, int from, int to) {
        List<String> reordered = new ArrayList<>(visible);
        reordered.add(to, reordered.remove(from));
        Set<String> visibleIds = new HashSet<>(visible);

        List<String> result = new ArrayList<>(all.size());
        int nextVisible = 0;
        for (String id : all) {
            result.add(visibleIds.contains(id) ? reordered.get(nextVisible++) : id);
        }
        return result;
    }
}
