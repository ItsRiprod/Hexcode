package com.riprod.hexcode.plugins.elementalism.glyphs.catalyst;

import java.text.DecimalFormat;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.util.ColorParseUtil;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.plugins.elementalism.components.assets.ElementAsset;
import com.riprod.hexcode.plugins.elementalism.components.hexes.ElementThreads;
import com.riprod.hexcode.plugins.elementalism.components.hexes.ElementalComponent;
import com.riprod.hexcode.utils.VfxUtil;

final class CatalystDebug {

    private CatalystDebug() {
    }

    @Nonnull
    static Message describe(@Nonnull ElementAsset element, @Nonnull HexContext hexContext) {
        var charge = hexContext.get(ElementalComponent.TYPE).charge(element.getId());
        var reached = element.getStages().stageFor(charge);
        var name = reached != null
                ? named(reached.stage().getName(), reached.stage().getId())
                : named(element.getName(), element.getId());
        var line = Message.translation("server.hexcode.elementalism.debug.charge")
                .param("color", ColorParseUtil.colorToHexString(
                        VfxUtil.resolvePrimaryColorRaw(element.vessel(null))))
                .param("charge", new DecimalFormat("0.#").format(charge))
                .param("name", name);
        line.getFormattedMessage().markupEnabled = true;

        var branches = hexContext.get(ElementThreads.TYPE).count(element.getId());
        return branches > 1
                ? Message.translation("server.hexcode.elementalism.debug.branches")
                        .param("charge", line)
                        .param("branches", branches)
                : line;
    }

    @Nonnull
    private static Message named(@Nullable String nameKey, @Nonnull String id) {
        return nameKey != null ? Message.translation(nameKey) : Message.raw(id);
    }
}
