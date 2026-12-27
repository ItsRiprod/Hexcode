package com.riprod.hexcode.plugins.elementalism.glyphs.catalyst;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.hypixel.hytale.server.core.Message;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.variables.HexVar;
import com.riprod.hexcode.core.common.glyphs.variables.NumberVar;
import com.riprod.hexcode.plugins.elementalism.components.assets.ElementAsset;
import com.riprod.hexcode.plugins.elementalism.components.hexes.ElementalComponent;
import com.riprod.hexcode.utils.HexVarUtil;

public class CatalystGlyph extends GlyphAsset {

    public static final String TYPE = "Catalyst";

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        var elementId = resolveElement(glyph, hexContext);
        if (elementId == null) {
            EffectsUtils.fail(glyph, hexContext, null, "Link a glyph whose single shape is an element");
            return;
        }
        hexContext.get(ElementalComponent.TYPE).activate(elementId, hexContext);
        HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
    }

    @Override
    public HexVar readValue(Glyph glyph, HexContext hexContext) {
        var elementId = resolveElement(glyph, hexContext);
        return new NumberVar(elementId != null ? hexContext.get(ElementalComponent.TYPE).charge(elementId) : 0f);
    }

    @Nonnull
    @Override
    public Message debug(Glyph glyph, HexContext hexContext, @Nullable HexVar value) {
        var elementId = resolveElement(glyph, hexContext);
        return elementId != null
                ? CatalystDebug.describe(ElementAsset.getAssetMap().getAsset(elementId), hexContext)
                : Message.raw(HexVarUtil.NONE);
    }

    @Nullable
    private static String resolveElement(Glyph glyph, HexContext hexContext) {
        var linked = GlyphAsset.of(glyph.linkedGlyph(CatalystGlyphSlots.ELEMENT, hexContext), GlyphAsset.class);
        if (linked == null) {
            return null;
        }
        var shapes = linked.getShapes();
        if (shapes.size() != 1) {
            return null;
        }
        var elementId = shapes.getFirst().getElement();
        return elementId != null && ElementAsset.getAssetMap().getAsset(elementId) != null ? elementId : null;
    }
}
