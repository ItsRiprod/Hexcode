package com.riprod.hexcode.plugins.hexCore.glyphs.utilities.dot;

import static com.riprod.hexcode.api.execution.IllegalOperationException.requirePosition;

import javax.annotation.Nullable;

import com.hypixel.hytale.logger.HytaleLogger;
import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.api.execution.IllegalOperationException;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.variables.HexVar;
import com.riprod.hexcode.core.common.glyphs.variables.NumberVar;

public class DotGlyph extends GlyphAsset {
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    public static final String TYPE = "Dot";

    @Nullable
    private HexVar compute(Glyph glyph, HexContext hexContext) {
        HexVar v = glyph.readSlot(DotGlyphSlots.V, hexContext);
        HexVar w = glyph.readSlot(DotGlyphSlots.W, hexContext);

        if (v == null && w == null) {
            return new NumberVar(0);
        }
        if (v == null || w == null) {
            return new NumberVar(v == null ? w.scalar() : v.scalar());
        }

        var vecV = requirePosition(v, hexContext.getAccessor());
        var vecW = requirePosition(w, hexContext.getAccessor());

        var dot = vecV.dot(vecW);

        return new NumberVar(dot);

    }

    @Override
    public HexVar readValue(Glyph glyph, HexContext hexContext) {
        try {
            HexVar self = hexContext.getOwnVariable(glyph.getId());

            if (self != null) {
                return self;
            }

            return compute(glyph, hexContext);
        } catch (IllegalOperationException e) {
            throw e;
        } catch (Exception e) {
            LOGGER.atSevere().withCause(e).log("Error occurred while computing dot product");
            return null;
        }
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
