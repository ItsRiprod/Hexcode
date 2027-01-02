package com.riprod.hexcode.plugins.hexCore.components.component;

import java.util.List;

import com.riprod.hexcode.core.common.hexes.component.SigilStroke;

public record ComponentCacheEntry(List<SigilStroke> sigil, String canonicalPayload,
        String sourceRaw) {
}
