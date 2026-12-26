package com.riprod.hexcode.plugins.hexCore.glyphs.utils;

import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.api.event.GlyphFizzleEvent;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;

public class BaseGlyph extends GlyphAsset {

    public static final String TYPE = "Base";

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        EffectsUtils.fail(glyph, hexContext, hexContext.getDefaultVariable(),
                GlyphFizzleEvent.Reason.NOT_IMPLEMENTED, null);
    }
}
