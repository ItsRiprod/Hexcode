package com.riprod.hexcode.utils;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.math.shape.Box;
import com.hypixel.hytale.math.vector.Transform;
import org.joml.Vector2d;
import org.joml.Vector3d;
import com.hypixel.hytale.server.core.modules.collision.CollisionMath;
import com.hypixel.hytale.server.core.modules.entity.component.BoundingBox;
import com.hypixel.hytale.server.core.modules.entity.component.Intangible;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.util.TargetUtil;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

public class TargetFilter {

    public static boolean isSelectable(@Nullable Ref<EntityStore> ref, ComponentAccessor<EntityStore> accessor) {
        if (ref == null || !ref.isValid()) {
            return false;
        }
        return accessor.getComponent(ref, Intangible.getComponentType()) == null
                && accessor.getComponent(ref, DeathComponent.getComponentType()) == null;
    }

    @Nullable
    public static Ref<EntityStore> getSmallestTarget(Ref<EntityStore> looker,
            List<Ref<EntityStore>> candidates, ComponentAccessor<EntityStore> accessor, double maxRange) {

        Transform look = TargetUtil.getLook(looker, accessor);
        return getSmallestTarget(look.getPosition(), look.getDirection(), candidates, accessor, maxRange);
    }

    @Nullable
    public static Ref<EntityStore> getSmallestTarget(Vector3d rayStart, Vector3d rayDir,
            List<Ref<EntityStore>> candidates, ComponentAccessor<EntityStore> accessor, double maxRange) {

        var hit = new Vector2d();
        var hits = new ArrayList<Ref<EntityStore>>();
        double firstTMin = Double.MAX_VALUE;
        double firstTMax = 0;

        for (var ref : candidates) {
            if (!rayIntersect(ref, rayStart, rayDir, accessor, hit) || hit.x > maxRange) {
                continue;
            }
            hits.add(ref);
            if (hit.x < firstTMin) {
                firstTMin = hit.x;
                firstTMax = hit.y;
            }
        }

        Ref<EntityStore> best = null;
        double bestVolume = Double.MAX_VALUE;

        for (var ref : hits) {
            if (!rayIntersect(ref, rayStart, rayDir, accessor, hit) || hit.x > firstTMax) {
                continue;
            }

            double volume = boundingVolume(ref, accessor);
            if (volume < bestVolume) {
                bestVolume = volume;
                best = ref;
            }
        }

        return best;
    }

    private static boolean rayIntersect(@Nullable Ref<EntityStore> ref, Vector3d rayStart, Vector3d rayDir,
            ComponentAccessor<EntityStore> accessor, Vector2d hit) {
        if (ref == null || !ref.isValid()) {
            return false;
        }
        TransformComponent transform = accessor.getComponent(ref, TransformComponent.getComponentType());
        BoundingBox bb = accessor.getComponent(ref, BoundingBox.getComponentType());
        if (transform == null || bb == null) {
            return false;
        }

        Vector3d pos = transform.getPosition();
        return CollisionMath.intersectRayAABB(
                rayStart, rayDir, pos.x, pos.y, pos.z, bb.getBoundingBox(), hit);
    }

    private static double boundingVolume(Ref<EntityStore> ref,
            ComponentAccessor<EntityStore> accessor) {
        BoundingBox bb = accessor.getComponent(ref, BoundingBox.getComponentType());
        if (bb == null) {
            return Double.MAX_VALUE;
        }
        Box box = bb.getBoundingBox();
        Vector3d min = box.getMin();
        Vector3d max = box.getMax();
        return (max.x - min.x) * (max.y - min.y) * (max.z - min.z);
    }
}
