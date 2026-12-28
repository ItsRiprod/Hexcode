package com.riprod.hexcode.plugins.hexCore.glyphs.utilities.component;

import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.registry.SlotSchema;

public class ComponentGlyph extends GlyphAsset {

    public static final String TYPE = "Component";

    @Override
    public SlotSchema slotSchema(Glyph glyph) {
        return ComponentPorts.schema(glyph);
    }

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        EffectsUtils.fail(glyph, hexContext, hexContext.getDefaultVariable(), "This component could not be read");
    }
}
