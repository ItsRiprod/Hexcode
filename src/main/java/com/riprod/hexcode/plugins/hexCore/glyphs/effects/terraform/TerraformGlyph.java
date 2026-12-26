package com.riprod.hexcode.plugins.hexCore.glyphs.effects.terraform;

import com.hypixel.hytale.logger.HytaleLogger;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;

public class TerraformGlyph extends GlyphAsset {
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    public static final String TYPE = "Terraform";

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        EffectsUtils.fail(glyph, hexContext, hexContext.getDefaultVariable(), "This glyph is still being developed");
    }
}
