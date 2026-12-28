package com.riprod.hexcode.core.common.glyphs.registry;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import javax.annotation.Nullable;

public record SlotSchema(Map<String, SlotConfig> configs, Map<String, String> folders) {
    public static final SlotSchema EMPTY = new SlotSchema(Map.of(), Map.of());

    public SlotSchema {
        folders = reachable(configs, folders);
    }

    public boolean isFolder(String key) {
        return folders.containsValue(key);
    }

    public List<String> ring(@Nullable String openFolder) {
        var ring = new ArrayList<String>();
        for (var key : configs.keySet()) {
            if (key.equals(openFolder)) {
                ring.addFirst(key);
            } else if (Objects.equals(folders.get(key), openFolder)) {
                ring.add(key);
            }
        }
        return ring;
    }

    public List<String> carriedBy(@Nullable String node, List<String> visible) {
        var carried = new ArrayList<String>();
        for (var key : configs.keySet()) {
            var carrier = key;
            while (carrier != null && !visible.contains(carrier)) {
                carrier = folders.get(carrier);
            }
            if (Objects.equals(carrier, node)) {
                carried.add(key);
            }
        }
        return carried;
    }

    private static Map<String, String> reachable(Map<String, SlotConfig> configs, Map<String, String> folders) {
        if (folders.isEmpty()) {
            return folders;
        }
        var kept = new LinkedHashMap<>(folders);
        kept.values().removeIf(folder -> !configs.containsKey(folder) || !configs.get(folder).isFoldable());
        kept.keySet().removeIf(key -> loops(key, kept));
        return kept;
    }

    private static boolean loops(String key, Map<String, String> folders) {
        var folder = folders.get(key);
        for (int i = 0; i < folders.size() && folder != null; i++) {
            if (folder.equals(key)) {
                return true;
            }
            folder = folders.get(folder);
        }
        return false;
    }
}
