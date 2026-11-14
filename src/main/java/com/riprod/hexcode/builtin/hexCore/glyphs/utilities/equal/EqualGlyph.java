package com.riprod.hexcode.builtin.hexCore.glyphs.utilities.equal;

import java.util.List;

import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.variables.HexVar;
import com.riprod.hexcode.utils.HexCompareUtil;

public class EqualGlyph extends GlyphAsset {
    public static final String TYPE = "Equal";

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        HexVar a = glyph.readSlot(EqualGlyphSlots.A, hexContext);
        HexVar b = glyph.readSlot(EqualGlyphSlots.B, hexContext);

        if (b == null) {
            assign(glyph, hexContext, a);
            return;
        }

        branch(glyph, hexContext, a, b);
    }

    private void assign(Glyph glyph, HexContext hexContext, HexVar value) {
        if (value != null) {
            glyph.writeOutput(value, hexContext);
        }
        HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
    }

    private void branch(Glyph glyph, HexContext hexContext, HexVar a, HexVar b) {
        boolean result = HexCompareUtil.isEqual(a, b);

        List<String> next = glyph.getNextLinks();

        List<String> greaterLinks = glyph.getLinks(EqualGlyphSlots.GREATER);
        List<String> lessLinks = glyph.getLinks(EqualGlyphSlots.LESS);

        List<String> selected;
        if (result) {
            selected = next;
        } else if (HexCompareUtil.isGreater(a, b)) {
            selected = greaterLinks;
        } else if (HexCompareUtil.isLess(a, b)) {
            selected = lessLinks;
        } else {
            selected = List.of();
        }
        HexExecuter.continueExecution(selected, hexContext);
    }
}
