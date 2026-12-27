package com.riprod.hexcode.plugins.hexCore.glyphs.utilities.subtract;

import static com.riprod.hexcode.api.execution.IllegalOperationException.requirePosition;

import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.variables.HexVar;
import com.riprod.hexcode.core.common.glyphs.variables.NumberVar;
import com.riprod.hexcode.core.common.glyphs.variables.PositionVar;
import com.riprod.hexcode.core.common.glyphs.variables.RotationVar;
import com.riprod.hexcode.core.common.glyphs.variables.TransformVar;

public class SubtractGlyph extends GlyphAsset {
    public static final String TYPE = "Subtract";

    private HexVar compute(Glyph glyph, HexContext hexContext) {
        var a = glyph.readSlot(SubtractGlyphSlots.A, hexContext);
        var b = glyph.readSlot(SubtractGlyphSlots.B, hexContext);
        if (a == null && b == null)
            return null;
        if (b == null)
            return a; // X - 0 = X, skip the math and return directly

        var baseType = a != null && glyph.hasLinks(SubtractGlyphSlots.A) ? a.type() : b.type();

        if (a == null)
            a = new NumberVar(0); // set A to 0 so that it results in 0 - B or -B

        ComponentAccessor<EntityStore> buf = hexContext.getAccessor();

        return switch (baseType) {
            case POSITION -> {
                var vect = requirePosition(a, buf);
                var vb = requirePosition(b, buf);
                yield new PositionVar(vect.sub(vb)); // if A = 0, then (0,0,0) - (bx,by,bz) = -b
            }
            case ROTATION -> {
                var v = a.rotation(buf);
                var vb = b.rotation(buf);
                yield new RotationVar(v.sub(vb));
            }
            case NUMBER -> new NumberVar(a.scalar() - b.scalar());
            case TRANSFORM -> {
                var t = a.transform(buf);
                var v = t.getPosition();
                var r = t.getRotation();
                var tb = b.transform(buf);
                var vb = tb.getPosition();
                var rb = tb.getRotation();
                yield new TransformVar(v.sub(vb), r.sub(rb));
            }
        };
    }

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        HexVar result = compute(glyph, hexContext);

        if (result != null) {
            glyph.writeOutput(result, hexContext);
        }

        HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
    }

    @Override
    public HexVar readValue(Glyph glyph, HexContext hexContext) {
        HexVar self = hexContext.getOwnVariable(glyph.getId());

        if (self != null) {
            return self;
        }
        return compute(glyph, hexContext);
    }
}
