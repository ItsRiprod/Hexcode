package com.riprod.hexcode.plugins.elementalism.glyphs.catalyst;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.util.ColorParseUtil;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.plugins.elementalism.components.assets.ElementAsset;
import com.riprod.hexcode.plugins.elementalism.components.hexes.ElementThreads;
import com.riprod.hexcode.plugins.elementalism.components.hexes.ElementalComponent;

final class CatalystDebug {

    private CatalystDebug() {
    }

    @Nonnull
    static Message describe(@Nonnull ElementAsset element, @Nonnull HexContext hexContext) {
        var charge = hexContext.get(ElementalComponent.TYPE).charge(element.getId());
        var reached = element.getStages().stageFor(charge);
        var line = reached != null
                ? Message.translation("server.hexcode.elementalism.debug.staged")
                        .param("stage", named(reached.stage().getName(), reached.stage().getId()))
                : Message.translation("server.hexcode.elementalism.debug.unstaged");
        return line
                .param("element", elementName(element))
                .param("charge", String.format("%.1f", charge))
                .param("branches", hexContext.get(ElementThreads.TYPE).count(element.getId()));
    }

    @Nonnull
    private static Message elementName(@Nonnull ElementAsset element) {
        var name = named(element.getName(), element.getId());
        var effects = element.getEffects();
        var color = effects != null ? effects.getPrimaryColor() : null;
        if (color == null) {
            return name;
        }
        var colored = Message.translation("server.hexcode.elementalism.debug.element")
                .param("color", ColorParseUtil.colorToHexString(color))
                .param("name", name);
        colored.getFormattedMessage().markupEnabled = true;
        return colored;
    }

    @Nonnull
    private static Message named(@Nullable String nameKey, @Nonnull String id) {
        return nameKey != null ? Message.translation(nameKey) : Message.raw(id);
    }
}
