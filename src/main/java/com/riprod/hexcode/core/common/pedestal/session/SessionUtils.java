package com.riprod.hexcode.core.common.pedestal.session;

import java.util.ArrayList;
import java.util.Set;

import javax.annotation.Nullable;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.logger.HytaleLogger;
import org.joml.Vector3i;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.block.BlockModule;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.context.CasterComponent;
import com.riprod.hexcode.core.common.context.ContextTransitionService;
import com.riprod.hexcode.core.common.hexes.component.Hex;
import com.riprod.hexcode.core.common.hexes.utils.HexUtils;
import com.riprod.hexcode.core.common.imbuement.asset.ImbuementProfileAsset;
import com.riprod.hexcode.core.common.pedestal.component.PedestalBlockComponent;
import com.riprod.hexcode.core.common.pedestal.entity.PedestalEntity;
import com.riprod.hexcode.core.common.pedestal.events.PedestalSystem;
import com.riprod.hexcode.core.common.pedestal.component.HexcasterCraftingComponent;
import com.riprod.hexcode.core.common.pedestal.constants.PedestalState;
import com.riprod.hexcode.core.common.pedestal.registries.PedestalContextRegistry;
import com.riprod.hexcode.core.common.pedestal.utils.PedestalItemUtil;
import com.riprod.hexcode.core.common.positioning.utils.HexEntities;
import com.riprod.hexcode.utils.LogScopes;

public class SessionUtils {

    private static final HytaleLogger logger = HytaleLogger.get(LogScopes.CRAFT);

    public static HexcodeSessionComponent createSession(CommandBuffer<EntityStore> buffer,
            PedestalBlockComponent pedestal, Vector3i pedestalLocation,
            Ref<EntityStore> ownerRef, boolean isOpen) {

        HexcodeSessionComponent session = new HexcodeSessionComponent(pedestalLocation, ownerRef, isOpen);

        session.setAnchorEntityRef(PedestalEntity.ensureAnchor(buffer, pedestal));

        buffer.addComponent(ownerRef, HexcodeSessionComponent.getComponentType(), session);

        pedestal.setSessionRef(ownerRef);

        HexcasterCraftingComponent craftingComp = buffer.getComponent(ownerRef,
                HexcasterCraftingComponent.getComponentType());
        if (craftingComp != null) {
            craftingComp.setSessionRef(ownerRef);
        }

        logger.atFine().log("session created at %s, open=%s", pedestalLocation, isOpen);
        return session;
    }

    public static void joinSession(CommandBuffer<EntityStore> buffer,
            Ref<EntityStore> ownerRef, Ref<EntityStore> participantRef) {

        HexcodeSessionComponent session = buffer.getComponent(ownerRef,
                HexcodeSessionComponent.getComponentType());
        if (session == null) return;

        session.addParticipant(participantRef);

        HexcasterCraftingComponent craftingComp = buffer.getComponent(participantRef,
                HexcasterCraftingComponent.getComponentType());
        if (craftingComp != null) {
            craftingComp.setSessionRef(ownerRef);
        }

        logger.atFine().log("player joined session at %s", session.getPedestalLocation());
    }

    public static boolean enterContext(CommandBuffer<EntityStore> buffer, Ref<EntityStore> player,
            String contextId) {
        var next = PedestalContextRegistry.get(contextId);
        if (next == null) {
            logger.atWarning().log("unknown pedestal context %s", contextId);
            return false;
        }
        var caster = buffer.getComponent(player, CasterComponent.getComponentType());
        var currentId = caster != null ? caster.getCurrentContext() : null;
        var current = PedestalContextRegistry.get(currentId);

        var session = buffer.getComponent(player, HexcodeSessionComponent.getComponentType());
        if (session != null) {
            if (current != null && current.getPedestalState() == PedestalState.CRAFTING) {
                saveHexToBook(buffer, player, session);
            }
            if (current == null || next.getPedestalState() == PedestalState.SELECTING) {
                refreshObelisks(buffer, player);
            }
        }
        return current != null
                ? ContextTransitionService.transitionFrom(buffer, player, currentId, contextId, next.getPriority())
                : ContextTransitionService.attemptEnter(buffer, player, contextId, next.getPriority());
    }

    private static void refreshObelisks(CommandBuffer<EntityStore> buffer, Ref<EntityStore> player) {
        var active = PedestalSession.of(player, buffer);
        if (active != null) {
            PedestalSystem.registerObelisks(buffer, buffer.getExternalData().getWorld(), active.pedestal());
        }
    }

    public static void saveHexToBook(CommandBuffer<EntityStore> buffer, Ref<EntityStore> playerRef,
            HexcodeSessionComponent session) {

        String slotKey = session.getActiveSlotKey();
        if (slotKey == null) {
            return;
        }

        var hex = snapshotActiveHex(buffer, session);
        if (hex == null) {
            return;
        }

        ItemStack stack = session.getStoredItem();
        if (stack == null || stack.isEmpty()) {
            return;
        }

        ImbuementProfileAsset profile = session.getProfile();
        if (profile == null) {
            return;
        }

        stack = profile.writeHex(stack, slotKey, hex);
        session.setStoredItem(stack);
    }

    @Nullable
    public static Hex snapshotActiveHex(ComponentAccessor<EntityStore> accessor, HexcodeSessionComponent session) {
        var live = session.getActiveHex(accessor);
        if (live == null) {
            return null;
        }
        var hex = live.clone();
        HexUtils.compress(hex);
        return hex;
    }

    public static void despawnPreviewScene(CommandBuffer<EntityStore> buffer, HexcodeSessionComponent session) {
        for (Ref<EntityStore> hexRef : session.getHexPreviewRefs()) {
            HexEntities.despawnHex(buffer, hexRef);
        }
        session.clearHexPreviewRefs();
    }

    public static void endSession(CommandBuffer<EntityStore> buffer, Ref<EntityStore> ownerRef,
            World world) {

        if (ownerRef == null || !ownerRef.isValid()) return;

        HexcodeSessionComponent session = buffer.getComponent(ownerRef,
                HexcodeSessionComponent.getComponentType());
        if (session == null) return;

        logger.atFine().log("ending session at %s", session.getPedestalLocation());

        Set<Ref<EntityStore>> participants = session.getParticipantRefs();
        for (Ref<EntityStore> pRef : new ArrayList<>(participants)) {
            if (pRef == null || !pRef.isValid()) continue;
            CasterComponent caster = buffer.getComponent(pRef, CasterComponent.getComponentType());
            if (caster != null && caster.getCurrentContext() != null) {
                ContextTransitionService.exit(buffer, pRef, caster.getCurrentContext());
            }
            HexcasterCraftingComponent craftingComp = buffer.getComponent(pRef,
                    HexcasterCraftingComponent.getComponentType());
            if (craftingComp != null) {
                craftingComp.clear(buffer);
            }
        }
        participants.clear();

        var activeContainer = session.getActiveContainerRef();
        if (activeContainer != null && !session.getHexPreviewRefs().contains(activeContainer)) {
            session.getHexPreviewRefs().add(activeContainer);
        }
        session.setActiveContainerRef(null);

        session.teardownStates(buffer);
        despawnPreviewScene(buffer, session);

        Ref<EntityStore> anchorNodeRef = session.getAnchorNodeRef();
        if (anchorNodeRef != null && anchorNodeRef.isValid()) {
            buffer.tryRemoveEntity(anchorNodeRef, RemoveReason.REMOVE);
            session.setAnchorNodeRef(null);
        }

        ItemStack itemStack = session.getStoredItem();
        if (itemStack != null && !itemStack.isEmpty()) {
            PedestalItemUtil.returnBookToPlayer(buffer, ownerRef, itemStack, session.getSourceSlot());
            session.setStoredItem(ItemStack.EMPTY);
        }

        Ref<EntityStore> displayRef = session.getImbuedItemDisplayRef();
        if (displayRef != null && displayRef.isValid()) {
            buffer.tryRemoveEntity(displayRef, RemoveReason.REMOVE);
            session.setImbuedItemDisplayRef(null);
        }

        Vector3i pedestalLoc = session.getPedestalLocation();
        PedestalBlockComponent pedestal = BlockModule.getComponent(
                PedestalBlockComponent.getComponentType(), world,
                pedestalLoc.x, pedestalLoc.y, pedestalLoc.z);
        if (pedestal != null) {
            PedestalSystem.updateState(buffer, pedestal, session, world, PedestalState.IDLE);
            pedestal.setSessionRef(null);
            pedestal.setBookAssetId(null);
        }

        session.setOwnerRef(null);
        session.setActiveSlotKey(null);
        session.setAnchorEntityRef(null);

        buffer.tryRemoveComponent(ownerRef, HexcodeSessionComponent.getComponentType());
    }

    @Nullable
    public static HexcodeSessionComponent resolveSession(PedestalBlockComponent pedestal,
            ComponentAccessor<EntityStore> accessor) {
        Ref<EntityStore> ownerRef = pedestal.getSessionRef();
        if (ownerRef == null || !ownerRef.isValid()) return null;
        return accessor.getComponent(ownerRef, HexcodeSessionComponent.getComponentType());
    }

    @Nullable
    public static Ref<EntityStore> getSessionRef(PedestalBlockComponent pedestal) {
        Ref<EntityStore> ownerRef = pedestal.getSessionRef();
        if (ownerRef == null || !ownerRef.isValid()) return null;
        return ownerRef;
    }

    @Nullable
    public static HexcodeSessionComponent resolveSessionByPlayer(Ref<EntityStore> playerRef,
            ComponentAccessor<EntityStore> accessor) {
        HexcodeSessionComponent session = accessor.getComponent(playerRef,
                HexcodeSessionComponent.getComponentType());
        if (session != null) return session;
        HexcasterCraftingComponent craftingComp = accessor.getComponent(playerRef,
                HexcasterCraftingComponent.getComponentType());
        if (craftingComp == null || !craftingComp.hasActiveSession()) return null;
        return accessor.getComponent(craftingComp.getSessionRef(), HexcodeSessionComponent.getComponentType());
    }

    @Nullable
    public static Ref<EntityStore> getSessionRefByPlayer(Ref<EntityStore> playerRef,
            ComponentAccessor<EntityStore> accessor) {
        HexcodeSessionComponent session = accessor.getComponent(playerRef,
                HexcodeSessionComponent.getComponentType());
        if (session != null) return playerRef;
        HexcasterCraftingComponent craftingComp = accessor.getComponent(playerRef,
                HexcasterCraftingComponent.getComponentType());
        if (craftingComp == null || !craftingComp.hasActiveSession()) return null;
        return craftingComp.getSessionRef();
    }
}
