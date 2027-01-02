package com.riprod.hexcode.core.common.pedestal.system;

import java.util.Objects;
import java.util.Set;

import javax.annotation.Nonnull;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.RootDependency;
import com.hypixel.hytale.component.system.WorldEventSystem;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.api.context.HexContextChangeEvent;
import com.riprod.hexcode.core.common.context.CasterComponent;
import com.riprod.hexcode.core.common.context.ContextTransitionService;
import com.riprod.hexcode.core.common.pedestal.component.HexcasterCraftingComponent;
import com.riprod.hexcode.core.common.pedestal.events.PedestalSystem;
import com.riprod.hexcode.core.common.pedestal.interfaces.PedestalContext;
import com.riprod.hexcode.core.common.pedestal.registries.PedestalContextRegistry;
import com.riprod.hexcode.core.common.pedestal.session.PedestalSession;
import com.riprod.hexcode.core.common.pedestal.session.SessionUtils;
import com.riprod.hexcode.core.common.pedestal.utils.GravityUtils;

public class SessionContextSystem extends WorldEventSystem<EntityStore, HexContextChangeEvent> {

    public SessionContextSystem() {
        super(HexContextChangeEvent.class);
    }

    @Nonnull
    @Override
    public Set<Dependency<EntityStore>> getDependencies() {
        return RootDependency.lastSet();
    }

    @Override
    public void handle(@Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> buffer,
            @Nonnull HexContextChangeEvent event) {
        var player = event.getPlayer();
        if (player == null || !player.isValid()) {
            return;
        }
        var caster = buffer.getComponent(player, CasterComponent.getComponentType());
        if (caster != null && !Objects.equals(caster.getCurrentContext(), event.getNewContextId())) {
            return;
        }
        var next = PedestalContextRegistry.get(event.getNewContextId());
        if (next != null) {
            enter(buffer, player, next);
        } else if (PedestalContextRegistry.get(event.getPreviousContextId()) != null) {
            leave(buffer, player, event.getNewContextId() == null);
        }
    }

    private static void enter(CommandBuffer<EntityStore> buffer, Ref<EntityStore> player, PedestalContext context) {
        ContextTransitionService.setInContextStat(buffer, player, true);
        GravityUtils.enterFly(buffer, player);

        var active = PedestalSession.of(player, buffer);
        if (active != null && active.session().isOwner(player)) {
            PedestalSystem.updateState(buffer, active.pedestal(), active.session(),
                    buffer.getExternalData().getWorld(), context.getPedestalState());
        }
    }

    private static void leave(CommandBuffer<EntityStore> buffer, Ref<EntityStore> player, boolean idle) {
        if (idle) {
            ContextTransitionService.setInContextStat(buffer, player, false);
        }
        GravityUtils.exitFly(buffer, player);

        var session = SessionUtils.resolveSessionByPlayer(player, buffer);
        if (session != null && session.isOwner(player)) {
            SessionUtils.endSession(buffer, player, buffer.getExternalData().getWorld());
            return;
        }
        if (session != null) {
            session.removeParticipant(player);
        }
        var crafting = buffer.getComponent(player, HexcasterCraftingComponent.getComponentType());
        if (crafting != null) {
            crafting.clear(buffer);
        }
    }
}
