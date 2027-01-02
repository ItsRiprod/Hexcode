package com.riprod.hexcode.plugins.hexCore.contexts.crafting.system;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.hypixel.hytale.builtin.mounts.MountedComponent;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.system.WorldEventSystem;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import org.joml.Vector3d;

import com.riprod.hexcode.core.common.pedestal.registries.PedestalContextRegistry;
import com.riprod.hexcode.core.common.pedestal.session.PedestalSession;
import com.riprod.hexcode.api.context.HexContextChangeEvent;
import com.riprod.hexcode.api.event.CraftingEvent;
import com.riprod.hexcode.core.common.hexes.component.Hex;
import com.riprod.hexcode.core.common.hexes.component.HexComponent;
import com.riprod.hexcode.core.common.obelisk.system.ObeliskDispatcher;
import com.riprod.hexcode.core.common.pedestal.component.PedestalBlockComponent;
import com.riprod.hexcode.core.common.pedestal.events.PedestalSystem;
import com.riprod.hexcode.plugins.hexCore.contexts.crafting.component.CraftingState;
import com.riprod.hexcode.plugins.hexCore.contexts.crafting.nodes.anchor.AnchorNodeHandler;
import com.riprod.hexcode.core.common.positioning.utils.HexEntities;
import com.riprod.hexcode.plugins.hexCore.contexts.crafting.utils.CraftingDragHandler;
import com.riprod.hexcode.plugins.hexCore.contexts.selecting.nodes.preview.PreviewNodeHandler;
import com.riprod.hexcode.core.common.pedestal.PedestalSlot;
import com.riprod.hexcode.core.common.pedestal.component.HexcasterCraftingComponent;
import com.riprod.hexcode.core.common.pedestal.entity.PedestalEntity;
import com.riprod.hexcode.core.common.pedestal.session.HexcodeSessionComponent;
import com.riprod.hexcode.core.common.pedestal.session.SessionUtils;

public class CraftingChangeListener extends WorldEventSystem<EntityStore, HexContextChangeEvent> {
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    public CraftingChangeListener() {
        super(HexContextChangeEvent.class);
    }

    @Override
    public void handle(@Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> buffer,
            @Nonnull HexContextChangeEvent event) {
        Ref<EntityStore> player = event.getPlayer();
        if (player == null || !player.isValid()) {
            return;
        }

        if (CraftingState.CONTEXT_ID.equals(event.getNewContextId())) {
            enter(buffer, player);
            return;
        }

        CraftingState state = buffer.getComponent(player, CraftingState.getComponentType());
        if (state == null) {
            return;
        }
        buffer.tryRemoveComponent(player, CraftingState.getComponentType());

        HexcasterCraftingComponent craftingComp = buffer.getComponent(player,
                HexcasterCraftingComponent.getComponentType());
        if (craftingComp != null) {
            CraftingDragHandler.endDrag(buffer, craftingComp.getDraggingRef(),
                    craftingComp.getHeadAnchorRef(), craftingComp);
        }
        var session = buffer.getComponent(player, HexcodeSessionComponent.getComponentType());
        if (session == null) {
            return;
        }

        var active = PedestalSession.of(player, buffer);
        teardownScene(buffer, player, session, active != null ? active.pedestal() : null);

        if (craftingComp != null) {
            craftingComp.clearCraftingState();
        }

        if (PedestalContextRegistry.get(event.getNewContextId()) == null) {
            HytaleServer.get().getEventBus().dispatchFor(CraftingEvent.class)
                    .dispatch(CraftingEvent.builder(CraftingEvent.Reason.EXITED_NORMAL, player)
                            .pedestalLocation(session.getPedestalLocation())
                            .build());
        }
    }

    private static void enter(CommandBuffer<EntityStore> buffer, Ref<EntityStore> player) {
        buffer.ensureComponent(player, HexcasterCraftingComponent.getComponentType());
        buffer.putComponent(player, CraftingState.getComponentType(), new CraftingState());

        var active = PedestalSession.of(player, buffer);
        if (active == null || !active.session().isOwner(player)) {
            return;
        }
        var session = active.session();

        String slotKey = session.getActiveSlotKey();
        if (slotKey == null) {
            return;
        }

        Vector3d anchorPos = PedestalEntity.getAnchorPosition(session.getPedestalLocation());
        Vector3d activePos = new Vector3d(
                anchorPos.x + PedestalSystem.ACTIVE_HEX_OFFSET.x,
                anchorPos.y + PedestalSystem.ACTIVE_HEX_OFFSET.y,
                anchorPos.z + PedestalSystem.ACTIVE_HEX_OFFSET.z);

        Ref<EntityStore> containerRef = session.getActiveContainerRef();
        if (containerRef == null || !containerRef.isValid()) {
            var profile = session.getProfile();
            PedestalSlot slotAsset = profile != null
                    ? profile.findSlot(session.getStoredItem(), slotKey) : null;
            if (slotAsset == null) {
                return;
            }
            containerRef = PreviewNodeHandler.spawnForSlot(buffer, session, player, anchorPos,
                    PedestalSystem.ACTIVE_HEX_OFFSET, slotKey, slotAsset, null);
            if (containerRef == null) {
                return;
            }
            session.setActiveContainerRef(containerRef);
        } else {
            TransformComponent transform = buffer.getComponent(containerRef, TransformComponent.getComponentType());
            if (transform != null) {
                transform.getPosition().set(activePos);
                transform.getRotation().set(0f, 0f, 0f);
            }
            if (buffer.getComponent(containerRef, MountedComponent.getComponentType()) != null) {
                buffer.removeComponent(containerRef, MountedComponent.getComponentType());
            }
        }

        var HexComp = AnchorNodeHandler.INSTANCE.prepareForCrafting(buffer, containerRef, session, slotKey);
        Hex hex = HexComp.getHex();

        Ref<EntityStore> rootNodeRef = AnchorNodeHandler.INSTANCE.spawnNode(buffer, HexComp,
                containerRef, activePos, player);
        session.setAnchorNodeRef(rootNodeRef);

        HexcasterCraftingComponent craftingComp = buffer.getComponent(player,
                HexcasterCraftingComponent.getComponentType());
        if (craftingComp != null) {
            craftingComp.setHoveredRef(null);
        }

        ObeliskDispatcher.dispatchEnterCrafting(buffer, active.pedestal(), player);
        HytaleServer.get().getEventBus().dispatchFor(CraftingEvent.class)
                .dispatch(CraftingEvent.builder(CraftingEvent.Reason.ENTERED_CRAFTING, player)
                        .pedestal(active.pedestal())
                        .hex(hex)
                        .slotKey(slotKey)
                        .build());
    }

    private static void teardownScene(CommandBuffer<EntityStore> buffer, Ref<EntityStore> player,
            HexcodeSessionComponent session, @Nullable PedestalBlockComponent pedestal) {
        if (pedestal != null) {
            ObeliskDispatcher.dispatchExitCrafting(buffer, pedestal, player);
        }
        SessionUtils.saveHexToBook(buffer, player, session);

        Ref<EntityStore> containerRef = session.getActiveContainerRef();
        if (containerRef != null && containerRef.isValid()) {
            HexComponent hexComp = buffer.getComponent(containerRef, HexComponent.getComponentType());
            if (hexComp != null) {
                HexEntities.despawnTree(buffer, hexComp);
            }
            buffer.tryRemoveEntity(containerRef, RemoveReason.REMOVE);
        }
        session.setActiveContainerRef(null);

        Ref<EntityStore> anchorNodeRef = session.getAnchorNodeRef();
        if (anchorNodeRef != null && anchorNodeRef.isValid()) {
            buffer.tryRemoveEntity(anchorNodeRef, RemoveReason.REMOVE);
        }
        session.setAnchorNodeRef(null);
        session.setActiveSlotKey(null);
    }
}
