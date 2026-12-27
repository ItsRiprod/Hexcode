package com.riprod.hexcode.plugins.hexCore.glyphs.utilities.position;

import static com.riprod.hexcode.api.execution.IllegalOperationException.requirePosition;

import org.joml.Vector3d;

import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.variables.HexVar;
import com.riprod.hexcode.core.common.glyphs.variables.PositionVar;

public class PositionValue extends GlyphAsset {
    public static final String TYPE = "Position";

    private HexVar compute(Glyph glyph, HexContext hexContext) {
        HexVar xVar = glyph.readSlot(PositionValueSlots.X, hexContext);
        HexVar yVar = glyph.readSlot(PositionValueSlots.Y, hexContext);
        HexVar zVar = glyph.readSlot(PositionValueSlots.Z, hexContext);

        var accessor = hexContext.getAccessor();

        return new PositionVar(
                new Vector3d(requirePosition(xVar, accessor).x, requirePosition(yVar, accessor).y, requirePosition(zVar, accessor).z));
    }

    @Override
    public HexVar readValue(Glyph glyph, HexContext hexContext) {
        HexVar self = hexContext.getOwnVariable(glyph.getId());

        if (self != null) {
            return self;
        }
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
