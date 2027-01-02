package com.riprod.hexcode.core.common.glyphs.plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import com.hypixel.hytale.logger.HytaleLogger;
import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;

public final class GlyphPluginList {
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final GlyphPluginList NONE = new GlyphPluginList(List.of());

    private final List<GlyphPlugin> active;

    private GlyphPluginList(List<GlyphPlugin> active) {
        this.active = active;
    }

    public static GlyphPluginList of(GlyphAsset asset, Glyph glyph, HexContext hexContext) {
        var plugins = asset.getPlugins();
        if (plugins.isEmpty())
            return NONE;
        var active = new ArrayList<GlyphPlugin>(plugins.size());
        for (var plugin : plugins) {
            try {
                if (plugin.applies(glyph, hexContext))
                    active.add(plugin);
            } catch (Exception e) {
                warn(plugin, glyph, e);
            }
        }
        return new GlyphPluginList(active);
    }

    public float volatilityCost(Glyph glyph, HexContext hexContext, float cost) {
        for (var plugin : this.active) {
            try {
                cost = plugin.volatilityCost(glyph, hexContext, cost);
            } catch (Exception e) {
                warn(plugin, glyph, e);
            }
        }
        return cost;
    }

    public boolean execute(Glyph glyph, HexContext hexContext) {
        if (this.active.isEmpty())
            return false;
        var state = new GlyphPluginState();
        for (var plugin : this.active) {
            try {
                plugin.onExecute(glyph, hexContext, state);
            } catch (Exception e) {
                warn(plugin, glyph, e);
                if (state.isOverride())
                    state.fail();
            }
            if (state.isFailed()) {
                HexExecuter.endBranch(hexContext);
                return true;
            }
            if (state.isOverride())
                return true;
        }
        return false;
    }

    public static void warn(GlyphPlugin plugin, Glyph glyph, Exception e) {
        LOGGER.atWarning().atMostEvery(5, TimeUnit.SECONDS).withCause(e)
                .log("glyph plugin %s failed on glyph %s", plugin.getId(), glyph.getGlyphId());
    }
}
