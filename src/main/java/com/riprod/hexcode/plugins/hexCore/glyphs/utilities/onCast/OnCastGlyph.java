package com.riprod.hexcode.plugins.hexCore.glyphs.utilities.onCast;

import com.riprod.hexcode.plugins.imbued.triggers.AbstractTriggerGlyph;
import com.riprod.hexcode.plugins.imbued.triggers.TriggerKey;

public class OnCastGlyph extends AbstractTriggerGlyph {

    public static final String TYPE = "OnCast";

    @Override
    public String triggerKey() {
        return TriggerKey.CAST;
    }
}
