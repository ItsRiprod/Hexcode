package com.riprod.hexcode.plugins.hexCore.glyphs.utilities.onPrimary;

import com.riprod.hexcode.plugins.imbued.triggers.AbstractTriggerGlyph;
import com.riprod.hexcode.plugins.imbued.triggers.TriggerKey;

public class OnPrimaryGlyph extends AbstractTriggerGlyph {

    public static final String TYPE = "OnPrimary";

    @Override
    public String triggerKey() {
        return TriggerKey.PRIMARY;
    }
}
