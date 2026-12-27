package com.riprod.hexcode.plugins.hexCore.glyphs.utilities.ceiling;

import static com.riprod.hexcode.api.execution.IllegalOperationException.requirePosition;

import org.joml.Vector3d;
import org.joml.Vector3f;

import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.math.vector.Rotation3f;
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
import com.riprod.hexcode.plugins.hexCore.glyphs.utilities.add.AddGlyphSlots;

public class CeilingGlyph extends GlyphAsset {
    public static final String TYPE = "Ceiling";

    private static double op(double v) {
        return Math.ceil(v);
    }

    private HexVar compute(Glyph glyph, HexContext hexContext) {
        HexVar a = glyph.readSlot(CeilingGlyphSlots.A, hexContext);
        if (a == null)
            return null;

        ComponentAccessor<EntityStore> buf = hexContext.getAccessor();

        var baseType = a.type();

        return switch (baseType) {
            case POSITION -> {
                var vect = requirePosition(a, buf);
                yield new PositionVar(new Vector3d(op(vect.x), op(vect.y), op(vect.z)));
            }
            case ROTATION -> {
                var v = a.rotation(buf);
                yield new RotationVar(new Rotation3f((float) op(v.x), (float) op(v.y), (float) op(v.z)));
            }
            case NUMBER -> new NumberVar(op(a.scalar()));
            case TRANSFORM -> {
                var t = a.transform(buf);
                var v = t.getPosition();
                yield new TransformVar(new Vector3d(op(v.x), op(v.y), op(v.z)), t.getRotation());
            }
            default -> a; // smth went wrong
        };
    }

    @Override
    public HexVar readValue(Glyph glyph, HexContext hexContext) {
        return compute(glyph, hexContext);
    }

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        HexVar result = compute(glyph, hexContext);
        if (result != null) {
            glyph.writeOutput(result, hexContext);
        }
        HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
    }
}
