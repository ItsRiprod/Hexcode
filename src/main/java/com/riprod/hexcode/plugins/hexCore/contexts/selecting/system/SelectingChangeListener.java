package com.riprod.hexcode.plugins.hexCore.contexts.selecting.system;

import javax.annotation.Nonnull;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.system.WorldEventSystem;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.pedestal.session.PedestalSession;
import com.riprod.hexcode.api.context.HexContextChangeEvent;
import com.riprod.hexcode.api.event.CraftingEvent;
import com.riprod.hexcode.plugins.hexCore.contexts.selecting.component.SelectingState;
import com.riprod.hexcode.plugins.hexCore.contexts.selecting.utils.SelectingScene;
import com.riprod.hexcode.core.common.pedestal.component.HexcasterCraftingComponent;
import com.riprod.hexcode.core.common.pedestal.session.HexcodeSessionComponent;
import com.riprod.hexcode.core.common.pedestal.session.SessionUtils;

public class SelectingChangeListener extends WorldEventSystem<EntityStore, HexContextChangeEvent> {

    public SelectingChangeListener() {
        super(HexContextChangeEvent.class);
    }

    @Override
    public void handle(@Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> buffer,
            @Nonnull HexContextChangeEvent event) {
        Ref<EntityStore> player = event.getPlayer();
        if (player == null || !player.isValid()) {
            return;
        }

        if (SelectingState.CONTEXT_ID.equals(event.getNewContextId())) {
            enter(buffer, player);
            return;
        }

        SelectingState state = buffer.getComponent(player, SelectingState.getComponentType());
        if (state == null) {
            return;
        }
        buffer.tryRemoveComponent(player, SelectingState.getComponentType());

        var session = buffer.getComponent(player, HexcodeSessionComponent.getComponentType());
        if (session != null) {
            SessionUtils.despawnPreviewScene(buffer, session);
        }
    }

    private static void enter(CommandBuffer<EntityStore> buffer, Ref<EntityStore> player) {
        buffer.ensureComponent(player, HexcasterCraftingComponent.getComponentType());
        buffer.putComponent(player, SelectingState.getComponentType(), new SelectingState());

        var active = PedestalSession.of(player, buffer);
        if (active == null || !active.session().isOwner(player)) {
            return;
        }
        var session = active.session();

        SelectingScene.spawnPreviews(buffer, player, active.pedestal(), session);

        var profile = session.getProfile();
        if (profile != null) {
            var slots = profile.resolveSlots(session.getStoredItem());
            if (profile.isSkipSelecting(session.getStoredItem()) && !slots.isEmpty()) {
                session.setPendingReenterSlotKey(slots.keySet().iterator().next());
            }
        }

        HytaleServer.get().getEventBus().dispatchFor(CraftingEvent.class)
                .dispatch(CraftingEvent.builder(CraftingEvent.Reason.ENTERED_SELECTING, player)
                        .pedestal(active.pedestal())
                        .build());
    }
}
