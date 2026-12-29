package com.riprod.hexcode.plugins.hexCore.contexts.crafting.nodes.slot.trilean;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.protocol.InteractionState;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.modules.entity.component.DisplayNameComponent;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.glyphs.component.Slot;
import com.riprod.hexcode.core.common.hover.component.HoverableComponent;
import com.riprod.hexcode.core.common.node.component.SlotComponent;
import com.riprod.hexcode.plugins.hexCore.contexts.crafting.nodes.slot.BaseSlotHandler;

public final class TrileanSlotHandler extends BaseSlotHandler {
    public static final TrileanSlotHandler INSTANCE = new TrileanSlotHandler();

    @Override
    public InteractionState click(CommandBuffer<EntityStore> accessor, Ref<EntityStore> node,
            Ref<EntityStore> playerRef) {
        var slotComp = accessor.getComponent(node, SlotComponent.getComponentType());
        var parentGlyph = glyphOf(accessor, node);
        if (slotComp == null || parentGlyph == null) return InteractionState.Failed;

        syncBeams(accessor, node);
        Slot slot = parentGlyph.getGlyph().getSlot(slotComp.getSlotKey());
        if (!(slot instanceof TrileanSlot booleanSlot)) return InteractionState.Failed;

        booleanSlot.setState(booleanSlot.getState().cycle());

        var marker = markerModel(booleanSlot, null);
        if (marker != null) {
            accessor.putComponent(node, ModelComponent.getComponentType(), new ModelComponent(marker));
        }

        accessor.putComponent(node, DisplayNameComponent.getComponentType(),
                new DisplayNameComponent(Message.translation(booleanSlot.displayLabel())));
        HoverableComponent hover = accessor.getComponent(node, HoverableComponent.getComponentType());
        if (hover != null) {
            hover.setHintText("description", Message.translation(booleanSlot.displayDescription()));
        }

        return InteractionState.Finished;
    }
}
