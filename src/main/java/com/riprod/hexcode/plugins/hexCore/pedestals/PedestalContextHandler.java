package com.riprod.hexcode.plugins.hexCore.pedestals;

import java.util.function.Consumer;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import org.joml.Vector3d;
import org.joml.Vector3i;

import javax.annotation.Nullable;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.pedestal.registries.PedestalContextRegistry;
import com.riprod.hexcode.api.event.CraftingEvent;
import com.riprod.hexcode.core.common.context.CasterComponent;
import com.riprod.hexcode.core.common.context.ContextTransitionService;
import com.riprod.hexcode.core.common.hexcaster.utils.PlayerUtils;
import com.riprod.hexcode.core.common.imbuement.asset.ImbuementProfileAsset;
import com.riprod.hexcode.core.common.imbuement.utils.ImbuementProfileUtils;
import com.riprod.hexcode.core.common.pedestal.component.PedestalBlockComponent;
import com.riprod.hexcode.core.common.pedestal.events.PedestalInteractEvent;
import com.riprod.hexcode.core.common.pedestal.events.PedestalSystem;
import com.riprod.hexcode.core.common.pedestal.component.HexcasterCraftingComponent;
import com.riprod.hexcode.core.common.pedestal.session.HexcodeSessionComponent;
import com.riprod.hexcode.core.common.pedestal.session.SessionUtils;
import com.riprod.hexcode.plugins.hexCore.contexts.selecting.component.SelectingState;
import com.riprod.hexcode.utils.HexSlot;
import com.riprod.hexcode.utils.VfxUtil;

import io.sentry.util.Pair;

public class PedestalContextHandler implements Consumer<PedestalInteractEvent> {
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final String OPEN_SOUND = "SFX_Arcane_Workbench_Open_Local";
    private static final String CLOSE_SOUND = "SFX_Deployable_Totem_Heal_Despawn";

    @Override
    public void accept(PedestalInteractEvent event) {
        try {
            handle(event);
        } catch (Exception e) {
            LOGGER.atSevere().withCause(e).log("pedestal interaction failed at %s", event.getBlockPos());
        }
    }

    private static void handle(PedestalInteractEvent event) {
        CommandBuffer<EntityStore> buffer = event.getBuffer();
        Ref<EntityStore> playerRef = event.getPlayerRef();
        PedestalBlockComponent pedestal = event.getPedestal();
        Vector3i blockPos = event.getBlockPos();
        World world = buffer.getExternalData().getWorld();

        Player player = buffer.getComponent(playerRef, Player.getComponentType());
        if (player == null) {
            return;
        }

        Ref<EntityStore> existingSessionRef = SessionUtils.getSessionRef(pedestal);
        HexcodeSessionComponent session = existingSessionRef != null
                ? buffer.getComponent(existingSessionRef, HexcodeSessionComponent.getComponentType())
                : null;

        Ref<EntityStore> playerSessionRef = SessionUtils.getSessionRefByPlayer(playerRef, buffer);
        if (playerSessionRef != null && !playerSessionRef.equals(existingSessionRef)) {
            deny(buffer, playerRef, pedestal, "You are already in another crafting session.");
            return;
        }

        if (session != null && !session.isOwner(playerRef)) {
            handleNonOwner(buffer, playerRef, pedestal, existingSessionRef, session);
            return;
        }

        if (session == null) {
            createSessionFromHeldItem(buffer, playerRef, player, pedestal, blockPos, world);
            return;
        }

        ItemStack storedItem = session.getStoredItem();
        if (storedItem == null || storedItem.isEmpty()) {
            SessionUtils.endSession(buffer, existingSessionRef, world);
            return;
        }

        var current = currentContext(buffer, playerRef);
        var center = EffectsUtils.blockCenter(blockPos);
        if (current == null) {
            VfxUtil.sound(OPEN_SOUND, center, buffer);
            var craftingComp = buffer.ensureAndGetComponent(playerRef,
                    HexcasterCraftingComponent.getComponentType());
            craftingComp.setSessionRef(existingSessionRef);
            var profile = session.getProfile();
            SessionUtils.enterContext(buffer, playerRef,
                    profile != null ? profile.getEntryContext() : SelectingState.CONTEXT_ID);
            return;
        }
        var returnContext = PedestalContextRegistry.get(current).getReturnContext(session);
        if (returnContext != null) {
            SessionUtils.enterContext(buffer, playerRef, returnContext);
            return;
        }
        VfxUtil.sound(CLOSE_SOUND, center, buffer);
        ContextTransitionService.exit(buffer, playerRef, current);
    }

    @Nullable
    private static String currentContext(CommandBuffer<EntityStore> buffer, @Nullable Ref<EntityStore> playerRef) {
        var caster = playerRef != null && playerRef.isValid()
                ? buffer.getComponent(playerRef, CasterComponent.getComponentType())
                : null;
        var id = caster != null ? caster.getCurrentContext() : null;
        return PedestalContextRegistry.get(id) != null ? id : null;
    }

    private static void handleNonOwner(CommandBuffer<EntityStore> buffer, Ref<EntityStore> playerRef,
            PedestalBlockComponent pedestal, Ref<EntityStore> sessionRef, HexcodeSessionComponent session) {

        boolean isParticipant = session.isParticipant(playerRef);
        var ownerContext = PedestalContextRegistry.get(currentContext(buffer, session.getOwnerRef()));
        var joinContext = ownerContext != null ? ownerContext.getJoinContext() : null;

        if (!isParticipant) {
            if (!session.isOpen()) {
                deny(buffer, playerRef, pedestal, "This pedestal is already in use!");
                return;
            }
            if (joinContext != null) {
                joinAsCollaborator(buffer, playerRef, sessionRef, joinContext);
                return;
            }
            PlayerRef pr = buffer.getComponent(playerRef, PlayerRef.getComponentType());
            if (pr != null) {
                pr.sendMessage(Message.raw("Waiting for the owner to finish setting up the pedestal."));
            }
            return;
        }

        var current = currentContext(buffer, playerRef);
        if (current != null) {
            ContextTransitionService.exit(buffer, playerRef, current);
        } else if (joinContext != null) {
            joinAsCollaborator(buffer, playerRef, sessionRef, joinContext);
        }
    }

    private static void joinAsCollaborator(CommandBuffer<EntityStore> buffer, Ref<EntityStore> playerRef,
            Ref<EntityStore> sessionRef, String contextId) {
        HexcasterCraftingComponent craftingComp = buffer.ensureAndGetComponent(playerRef,
                HexcasterCraftingComponent.getComponentType());
        SessionUtils.joinSession(buffer, sessionRef, playerRef);
        craftingComp.setSessionRef(sessionRef);
        SessionUtils.enterContext(buffer, playerRef, contextId);
    }

    private static void createSessionFromHeldItem(CommandBuffer<EntityStore> buffer, Ref<EntityStore> playerRef,
            Player player, PedestalBlockComponent pedestal, Vector3i blockPos, World world) {

        Pair<ItemStack, ItemStack> held = PlayerUtils.getItemFromHands(buffer, playerRef);
        ItemStack mainHand = held.getFirst();
        ItemStack utilityHand = held.getSecond();

        ItemStack chosen = null;
        HexSlot chosenSlot = null;
        ImbuementProfileAsset profile = null;
        if (mainHand != null && !mainHand.isEmpty()) {
            profile = ImbuementProfileUtils.first(mainHand);
            if (profile != null) {
                chosen = mainHand;
                chosenSlot = HexSlot.MainHand;
            }
        }
        if (profile == null && utilityHand != null && !utilityHand.isEmpty()) {
            profile = ImbuementProfileUtils.first(utilityHand);
            if (profile != null) {
                chosen = utilityHand;
                chosenSlot = HexSlot.OffHand;
            }
        }
        if (profile == null) {
            return;
        }

        HexcodeSessionComponent session = SessionUtils.createSession(buffer, pedestal, blockPos,
                playerRef, !pedestal.isPerPlayer());
        PedestalSystem.handleItemPlacement(buffer, player, chosen, chosenSlot, pedestal, session, blockPos);
        VfxUtil.particle("Area_Pulse", new Vector3d(blockPos.x, blockPos.y, blockPos.z), buffer);
        PedestalSystem.handleReady(buffer, session, pedestal, world);
    }

    private static void deny(CommandBuffer<EntityStore> buffer, Ref<EntityStore> playerRef,
            PedestalBlockComponent pedestal, String message) {
        PlayerRef pr = buffer.getComponent(playerRef, PlayerRef.getComponentType());
        if (pr != null) {
            pr.sendMessage(Message.raw(message));
        }
        HytaleServer.get().getEventBus().dispatchFor(CraftingEvent.class)
                .dispatch(CraftingEvent.builder(CraftingEvent.Reason.DENIED_PEDESTAL_BUSY, playerRef)
                        .pedestal(pedestal)
                        .message(message)
                        .build());
    }
}
