package com.riprod.hexcode.plugins.hexCore.contexts.unlocking.systems;

import javax.annotation.Nonnull;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.system.WorldEventSystem;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.NotificationUtil;
import com.riprod.hexcode.core.common.pedestal.session.PedestalSession;
import com.riprod.hexcode.api.context.HexContextChangeEvent;
import com.riprod.hexcode.plugins.hexCore.contexts.unlocking.components.UnlockingState;
import com.riprod.hexcode.plugins.hexCore.obelisks.sigil.SigilObelisk;

public class UnlockingChangeSystem extends WorldEventSystem<EntityStore, HexContextChangeEvent> {

    public UnlockingChangeSystem() {
        super(HexContextChangeEvent.class);
    }

    @Override
    public void handle(@Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> buffer,
            @Nonnull HexContextChangeEvent event) {
        var player = event.getPlayer();
        if (player == null || !player.isValid()) {
            return;
        }

        if (UnlockingState.CONTEXT_ID.equals(event.getNewContextId())) {
            enter(buffer, player);
            return;
        }

        if (buffer.getComponent(player, UnlockingState.getComponentType()) != null) {
            buffer.tryRemoveComponent(player, UnlockingState.getComponentType());
        }
    }

    private static void enter(CommandBuffer<EntityStore> buffer, Ref<EntityStore> player) {
        buffer.putComponent(player, UnlockingState.getComponentType(), new UnlockingState());

        var active = PedestalSession.of(player, buffer);
        if (active == null || !active.session().isOwner(player)) {
            return;
        }
        if (SigilObelisk.sessionLocked(buffer, active.session())) {
            var pr = buffer.getComponent(player, PlayerRef.getComponentType());
            if (pr != null) {
                NotificationUtil.sendNotification(pr.getPacketHandler(),
                        Message.translation("hexcode.sigils.locked.title"),
                        Message.translation("hexcode.sigils.locked.drawPrompt"));
            }
        }
    }
}
