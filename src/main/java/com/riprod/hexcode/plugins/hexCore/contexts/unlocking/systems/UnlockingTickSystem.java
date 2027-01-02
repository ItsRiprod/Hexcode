package com.riprod.hexcode.plugins.hexCore.contexts.unlocking.systems;

import javax.annotation.Nonnull;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.NotificationUtil;
import com.riprod.hexcode.core.common.pedestal.session.PedestalSession;
import com.riprod.hexcode.core.common.context.CasterComponent;
import com.riprod.hexcode.core.common.context.ContextTransitionService;
import com.riprod.hexcode.core.common.pedestal.session.SessionUtils;
import com.riprod.hexcode.core.common.pedestal.utils.PedestalBlockUtil;
import com.riprod.hexcode.plugins.hexCore.contexts.crafting.component.CraftingState;
import com.riprod.hexcode.plugins.hexCore.contexts.unlocking.components.UnlockingState;
import com.riprod.hexcode.plugins.hexCore.obelisks.sigil.SigilObelisk;

public class UnlockingTickSystem extends EntityTickingSystem<EntityStore> {

    @Override
    public Query<EntityStore> getQuery() {
        return UnlockingState.getComponentType();
    }

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk,
            @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> buffer) {
        var player = chunk.getReferenceTo(index);
        var active = PedestalSession.of(player, buffer);
        if (active == null || !active.session().isOwner(player)
                || PedestalBlockUtil.outsideRadius(buffer, player, active.pedestal())) {
            ContextTransitionService.exit(buffer, player, UnlockingState.CONTEXT_ID);
            return;
        }
        var session = active.session();

        var caster = chunk.getComponent(index, CasterComponent.getComponentType());
        if (caster != null) {
            caster.consumePrimaryPressed();
            caster.consumePrimaryReleased();
            caster.consumeAbilityPressed();
        }

        var slotKey = SigilObelisk.soleSlotKey(session);
        if (slotKey == null) {
            ContextTransitionService.exit(buffer, player, UnlockingState.CONTEXT_ID);
            return;
        }

        if (SigilObelisk.sessionLocked(buffer, session)) {
            if (!SigilObelisk.bound(active.pedestal(), buffer)) {
                var pr = buffer.getComponent(player, PlayerRef.getComponentType());
                if (pr != null) {
                    NotificationUtil.sendNotification(pr.getPacketHandler(),
                            Message.translation("hexcode.sigils.locked.title"),
                            Message.translation("hexcode.sigils.locked.needObelisk"));
                }
                ContextTransitionService.exit(buffer, player, UnlockingState.CONTEXT_ID);
            }
            return;
        }

        session.setActiveSlotKey(slotKey);
        session.setPendingReenterSlotKey(null);
        SessionUtils.enterContext(buffer, player, CraftingState.CONTEXT_ID);
    }
}
