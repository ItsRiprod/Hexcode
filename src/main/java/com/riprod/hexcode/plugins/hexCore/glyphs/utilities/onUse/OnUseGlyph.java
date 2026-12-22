package com.riprod.hexcode.plugins.hexCore.glyphs.utilities.onUse;

import com.riprod.hexcode.plugins.imbued.triggers.AbstractTriggerGlyph;
import com.riprod.hexcode.plugins.imbued.triggers.TriggerKey;

public class OnUseGlyph extends AbstractTriggerGlyph {

    public static final String TYPE = "OnUse";

    @Override
    public String triggerKey() {
        return TriggerKey.USE;
    }
}
