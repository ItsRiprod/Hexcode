package com.riprod.hexcode.core.common.node;

import javax.annotation.Nullable;

import org.joml.Vector3d;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.protocol.InteractionState;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.config.HexcodeConfig;
import com.riprod.hexcode.core.common.node.component.NodeAction;
import com.riprod.hexcode.core.common.node.component.NodeComponent;
import com.riprod.hexcode.utils.VfxUtil;

public class NodeRouter {

    public static InteractionState enter(CommandBuffer<EntityStore> accessor,
            Ref<EntityStore> nodeRef, Ref<EntityStore> playerRef) {
        NodeInterface handler = resolve(accessor, nodeRef);
        if (handler == null)
            return InteractionState.Failed;
        InteractionState result = handler.enter(accessor, nodeRef, playerRef);
        if (result == InteractionState.Finished) {
            play(NodeAction.DRAG, accessor, nodeRef);
        }
        return result;
    }

    public static InteractionState click(CommandBuffer<EntityStore> accessor,
            Ref<EntityStore> nodeRef, Ref<EntityStore> playerRef) {
        NodeInterface handler = resolve(accessor, nodeRef);
        if (handler == null)
            return InteractionState.Failed;
        InteractionState result = handler.click(accessor, nodeRef, playerRef);
        if (result == InteractionState.Finished) {
            play(NodeAction.CLICK, accessor, nodeRef);
        }
        return result;
    }

    public static InteractionState drag(CommandBuffer<EntityStore> accessor, Ref<EntityStore> nodeRef,
            Ref<EntityStore> playerRef) {
        NodeInterface handler = resolve(accessor, nodeRef);
        if (handler == null)
            return InteractionState.Failed;
        return handler.tick(accessor, nodeRef, playerRef);
    }

    public static void exit(CommandBuffer<EntityStore> accessor, Ref<EntityStore> nodeRef,
            Ref<EntityStore> playerRef) {
        var handler = resolve(accessor, nodeRef);
        if (handler == null)
            return;
        play(handler.exit(accessor, nodeRef, playerRef), accessor, nodeRef);
    }

    public static void ability(CommandBuffer<EntityStore> accessor, Ref<EntityStore> nodeRef,
            InteractionType inputType, Ref<EntityStore> playerRef) {
        var handler = resolve(accessor, nodeRef);
        if (handler == null)
            return;
        play(handler.ability(accessor, nodeRef, inputType, playerRef), accessor, nodeRef);
    }

    public static void hover(CommandBuffer<EntityStore> accessor, Ref<EntityStore> nodeRef,
            Ref<EntityStore> playerRef) {
        NodeInterface handler = resolve(accessor, nodeRef);
        if (handler == null)
            return;
        handler.hover(accessor, nodeRef, playerRef);
        play(NodeAction.HOVER, accessor, nodeRef);
    }

    public static void unhover(CommandBuffer<EntityStore> accessor, Ref<EntityStore> nodeRef,
            Ref<EntityStore> playerRef) {
        NodeInterface handler = resolve(accessor, nodeRef);
        if (handler == null)
            return;
        handler.unhover(accessor, nodeRef, playerRef);
    }

    private static NodeInterface resolve(CommandBuffer<EntityStore> accessor, Ref<EntityStore> nodeRef) {
        NodeComponent nodeComp = accessor.getComponent(nodeRef, NodeComponent.getComponentType());
        if (nodeComp == null)
            return null;
        String configId = nodeComp.getConfigId();
        if (configId == null)
            return null;
        NodeConfig config = NodeConfig.getAssetMap().getAsset(configId);
        return config != null ? config.handler() : null;
    }

    private static void play(@Nullable NodeAction action, CommandBuffer<EntityStore> accessor,
            Ref<EntityStore> nodeRef) {
        var transform = accessor.getComponent(nodeRef, TransformComponent.getComponentType());
        if (action != null && transform != null) {
            play(action, transform.getPosition(), accessor);
        }
    }

    public static void play(NodeAction action, Vector3d position, CommandBuffer<EntityStore> accessor) {
        VfxUtil.sound(HexcodeConfig.get().nodeSound(action), position, accessor);
    }
}
