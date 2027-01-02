package com.riprod.hexcode.utils;

import javax.annotation.Nullable;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Ref;
import org.joml.Vector3d;
import com.hypixel.hytale.protocol.ChangeVelocityType;
import com.hypixel.hytale.server.core.entity.knockback.KnockbackComponent;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.physics.component.Velocity;
import com.hypixel.hytale.server.core.modules.projectile.config.StandardPhysicsProvider;
import com.hypixel.hytale.server.core.modules.splitvelocity.VelocityConfig;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;

public class VelocityUtil {

    public static boolean isPhysicsTicked(Ref<EntityStore> ref, ComponentAccessor<EntityStore> buffer) {
        return buffer.getComponent(ref, StandardPhysicsProvider.getComponentType()) != null
                && buffer.getComponent(ref, HeadRotation.getComponentType()) != null;
    }

    public static boolean facesVelocity(Ref<EntityStore> ref, ComponentAccessor<EntityStore> buffer) {
        var physics = buffer.getComponent(ref, StandardPhysicsProvider.getComponentType());
        return physics != null && physics.getPhysicsConfig().toPacket().computeYaw;
    }

    public static Vector3d currentVelocity(Ref<EntityStore> ref, ComponentAccessor<EntityStore> buffer) {
        var vel = buffer.getComponent(ref, Velocity.getComponentType());
        return vel != null ? new Vector3d(vel.getVelocity()) : new Vector3d();
    }

    public static void applyVelocity(Ref<EntityStore> ref, Vector3d velocity,
            ChangeVelocityType type, VelocityConfig config,
            CommandBuffer<EntityStore> buffer) {
        if (isPhysicsTicked(ref, buffer)) {
            var physics = buffer.getComponent(ref, StandardPhysicsProvider.getComponentType());
            var forceState = physics.getForceProviderStandardState();
            if (type == ChangeVelocityType.Set) {
                forceState.nextTickVelocity.set(velocity);
            } else {
                forceState.externalVelocity.add(velocity);
            }
            if (physics.getState() != StandardPhysicsProvider.STATE.ACTIVE) {
                physics.setState(StandardPhysicsProvider.STATE.ACTIVE);
            }
            return;
        }

        Velocity vel = buffer.getComponent(ref, Velocity.getComponentType());
        if (vel != null) {
            vel.addInstruction(new Vector3d(velocity), config, type);
        }
    }

    public static void knockback(Ref<EntityStore> ref, Vector3d velocity, ChangeVelocityType type,
            @Nullable VelocityConfig config, float duration, CommandBuffer<EntityStore> buffer) {
        var knockback = new KnockbackComponent();
        knockback.setVelocity(velocity);
        knockback.setVelocityType(type);
        knockback.setVelocityConfig(config);
        knockback.setDuration(duration);
        buffer.putComponent(ref, KnockbackComponent.getComponentType(), knockback);
    }

    public static double knockbackScale(Ref<EntityStore> ref, ComponentAccessor<EntityStore> accessor) {
        var npc = accessor.getComponent(ref, NPCComponent.getComponentType());
        var role = npc != null ? npc.getRole() : null;
        return role != null && role.getKnockbackScale() > 0 ? role.getKnockbackScale() : 1;
    }
}
