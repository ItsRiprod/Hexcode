package com.riprod.hexcode.plugins.hexCore.glyphs.deprecated;

import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;

public class DeprecatedGlyph extends GlyphAsset {
    public static final String TYPE = "Deprecated";

    public DeprecatedGlyph() {
        this.isDeprecated = true;
    }

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        EffectsUtils.fail(glyph, hexContext, hexContext.getDefaultVariable(), "This glyph no longer exists");
    }
}
