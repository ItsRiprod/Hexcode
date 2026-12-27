package com.riprod.hexcode.plugins.hexCore.glyphs.utilities.color;

import static com.riprod.hexcode.api.execution.IllegalOperationException.requirePosition;

import com.hypixel.hytale.protocol.Color;
import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.component.Slot;
import com.riprod.hexcode.core.common.glyphs.variables.ColorVar;
import com.riprod.hexcode.core.common.glyphs.variables.HexVar;
import com.riprod.hexcode.core.common.glyphs.variables.NumberVar;

public class ColorGlyph extends GlyphAsset {
    public static final String TYPE = "Color";

    private static final double CHANNEL_MAX = 255.0;

    private double[] resolveRgba(Glyph glyph, HexContext hexContext) {
        var buf = hexContext.getAccessor();
        var r = requirePosition(glyph.readSlot(ColorGlyphSlots.R, hexContext, NumberVar::new), buf).x;
        var g = requirePosition(glyph.readSlot(ColorGlyphSlots.G, hexContext, NumberVar::new), buf).y;
        var b = requirePosition(glyph.readSlot(ColorGlyphSlots.B, hexContext, NumberVar::new), buf).z;
        var a = glyph.readSlot(ColorGlyphSlots.A, hexContext, NumberVar::new).scalar();

        return new double[] {
                Math.clamp(r, 0, CHANNEL_MAX),
                Math.clamp(g, 0, CHANNEL_MAX),
                Math.clamp(b, 0, CHANNEL_MAX),
                Math.clamp(a, 0, CHANNEL_MAX)
        };
    }

    @Override
    public HexVar readValue(Glyph glyph, HexContext hexContext) {
        double[] rgba = resolveRgba(glyph, hexContext);
        return new ColorVar(rgba[0], rgba[1], rgba[2], rgba[3]);
    }

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        double[] rgba = resolveRgba(glyph, hexContext);

        var effects = hexContext.mutableEffects();
        if (isWired(glyph, ColorGlyphSlots.R) || isWired(glyph, ColorGlyphSlots.G)
                || isWired(glyph, ColorGlyphSlots.B)) {
            effects.setPrimaryColor(new Color(toByte(rgba[0]), toByte(rgba[1]), toByte(rgba[2])));
        }

        // an unwired alpha slot must not clobber an upstream Alpha 0 and re-enable its
        // particles
        if (isWired(glyph, ColorGlyphSlots.A)) {
            effects.setAlpha((float) (rgba[3] / CHANNEL_MAX));
        }

        HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
    }

    private static boolean isWired(Glyph glyph, String slotKey) {
        Slot slot = glyph.getSlots().get(slotKey);
        return slot != null && slot.getFirstLink() != null;
    }

    private static byte toByte(double channel) {
        return (byte) Math.round(channel);
    }
}
