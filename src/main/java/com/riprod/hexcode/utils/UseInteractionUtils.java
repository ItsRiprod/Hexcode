package com.riprod.hexcode.utils;

import javax.annotation.Nullable;

import org.joml.Vector3i;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.protocol.BlockPosition;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.entity.Entity;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.entity.InteractionManager;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.ecs.UseBlockEvent;
import com.hypixel.hytale.server.core.event.events.ecs.UseEntityEvent;
import com.hypixel.hytale.server.core.modules.entity.tracker.NetworkId;
import com.hypixel.hytale.server.core.modules.interaction.InteractionModule;
import com.hypixel.hytale.server.core.modules.interaction.Interactions;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.Interaction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.RootInteraction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.util.InteractionValidation;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.chunk.BlockOperations;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

public final class UseInteractionUtils {

    public enum Outcome {
        STARTED,
        UNAVAILABLE,
        TOO_FAR,
        REFUSED
    }

    private UseInteractionUtils() {
    }

    public static Outcome useBlock(CommandBuffer<EntityStore> buffer, @Nullable Ref<EntityStore> user, World world,
            Vector3i block, @Nullable Runnable onCompletion) {
        var manager = managerOf(user, buffer);
        if (manager == null) {
            return Outcome.UNAVAILABLE;
        }
        var chunkStore = world.getChunkStore();
        var raw = new BlockPosition(block.x, block.y, block.z);
        var base = BlockOperations.resolveBaseBlockPosition(chunkStore, raw);
        var position = new Vector3i(base.x, base.y, base.z);
        var blockType = BlockAccess.blockType(world, position);
        var root = blockType != null && !blockType.isUnknown()
                ? rootOf(blockType.getInteractions().get(InteractionType.Use))
                : null;
        if (root == null) {
            return Outcome.UNAVAILABLE;
        }
        if (!isAllowed(world, root)) {
            return Outcome.REFUSED;
        }
        var context = InteractionContext.forInteraction(manager, user, InteractionType.Use, buffer);
        context.getMetaStore().putMetaObject(Interaction.TARGET_BLOCK, base);
        context.getMetaStore().putMetaObject(Interaction.TARGET_BLOCK_RAW, raw);
        var pre = new UseBlockEvent.Pre(chunkStore, InteractionType.Use, context, position, blockType);
        buffer.invoke(user, pre);
        if (pre.isCancelled()) {
            return Outcome.REFUSED;
        }
        start(manager, context, root, Entity.UNASSIGNED_ID, base, onCompletion);
        buffer.invoke(user, new UseBlockEvent.Post(chunkStore, InteractionType.Use, context, position, blockType));
        return Outcome.STARTED;
    }

    public static Outcome useEntity(CommandBuffer<EntityStore> buffer, @Nullable Ref<EntityStore> user,
            Ref<EntityStore> target) {
        var manager = managerOf(user, buffer);
        if (manager == null || !isPlayer(user, buffer) || isPlayer(target, buffer)) {
            return Outcome.UNAVAILABLE;
        }
        var interactions = buffer.getComponent(target, Interactions.getComponentType());
        var root = interactions != null ? rootOf(interactions.getInteractionId(InteractionType.Use)) : null;
        if (root == null) {
            return Outcome.UNAVAILABLE;
        }
        var context = InteractionContext.forInteraction(manager, user, InteractionType.Use, buffer);
        if (!InteractionValidation.canPlayerInteractWithEntity(user, buffer, context.getHeldItem(), target)) {
            return Outcome.TOO_FAR;
        }
        if (!isAllowed(buffer.getExternalData().getWorld(), root)) {
            return Outcome.REFUSED;
        }
        context.getMetaStore().putMetaObject(Interaction.TARGET_ENTITY, target);
        var pre = new UseEntityEvent.Pre(InteractionType.Use, context, target);
        buffer.invoke(user, pre);
        if (pre.isCancelled()) {
            return Outcome.REFUSED;
        }
        var networkId = buffer.getComponent(target, NetworkId.getComponentType());
        start(manager, context, root, networkId != null ? networkId.getId() : Entity.UNASSIGNED_ID, null, null);
        buffer.invoke(user, new UseEntityEvent.Post(InteractionType.Use, context, target));
        return Outcome.STARTED;
    }

    private static void start(InteractionManager manager, InteractionContext context, RootInteraction root,
            int targetEntityId, @Nullable BlockPosition targetBlock, @Nullable Runnable onCompletion) {
        var chain = manager.initChain(InteractionType.Use, context, root, targetEntityId, targetBlock, false);
        chain.setOnCompletion(onCompletion);
        manager.queueExecuteChain(chain);
    }

    @Nullable
    private static InteractionManager managerOf(@Nullable Ref<EntityStore> user, CommandBuffer<EntityStore> buffer) {
        return HexRefs.isLive(user, buffer)
                ? buffer.getComponent(user, InteractionModule.get().getInteractionManagerComponent())
                : null;
    }

    @Nullable
    private static RootInteraction rootOf(@Nullable String interactionId) {
        return interactionId != null ? RootInteraction.getAssetMap().getAsset(interactionId) : null;
    }

    private static boolean isAllowed(World world, RootInteraction root) {
        return world.getGameplayConfig().getWorldConfig().isRootInteractionAllowed(root);
    }

    private static boolean isPlayer(Ref<EntityStore> ref, CommandBuffer<EntityStore> buffer) {
        return buffer.getComponent(ref, Player.getComponentType()) != null;
    }
}
