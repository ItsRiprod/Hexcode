package com.riprod.hexcode.plugins.hexCore.glyphs.selectors.arc.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import org.joml.Vector3d;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.selector.Selector;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.core.common.effects.registry.GlyphEffects;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.utils.TargetFilter;
import com.riprod.hexcode.utils.VfxUtil;

public class ArcUtils {
    private static final float BEAM_THICKNESS = 0.15f;
    private static final float BEAM_DURATION = 0.5f;
    private static final int PARTICLES_PER_ARC = 8;

    private ArcUtils() {
    }

    public static Ref<EntityStore> getNextArcTarget(
            Vector3d fromPosition, float maxDistance, Set<UUID> visited,
            Predicate<Ref<EntityStore>> filter, CommandBuffer<EntityStore> buffer) {

        List<Ref<EntityStore>> candidates = new ArrayList<>();

        Selector.selectNearbyEntities(buffer, fromPosition, maxDistance, candidates::add, ref -> {
            if (!TargetFilter.isSelectable(ref, buffer) || !filter.test(ref)) return false;
            UUIDComponent uuid = buffer.getComponent(ref, UUIDComponent.getComponentType());
            if (uuid == null) return false;
            if (visited.contains(uuid.getUuid())) return false;

            TransformComponent tc = buffer.getComponent(ref, TransformComponent.getComponentType());
            return tc != null;
        });

        if (candidates.isEmpty()) return null;

        Ref<EntityStore> best = null;
        double bestDistSq = Double.POSITIVE_INFINITY;
        for (Ref<EntityStore> candidate : candidates) {
            TransformComponent tc = buffer.getComponent(candidate, TransformComponent.getComponentType());
            if (tc == null) continue;
            Vector3d p = tc.getPosition();
            double dx = p.x - fromPosition.x;
            double dy = p.y - fromPosition.y;
            double dz = p.z - fromPosition.z;
            double dSq = dx * dx + dy * dy + dz * dz;
            if (dSq < bestDistSq) {
                bestDistSq = dSq;
                best = candidate;
            }
        }
        return best;
    }

    public static void draw(Vector3d from, Vector3d to, GlyphEffects effects, CommandBuffer<EntityStore> buffer) {
        VfxUtil.line(buffer, from, to, VfxUtil.resolvePrimaryColor(effects), BEAM_THICKNESS, BEAM_DURATION, 0,
                VfxUtil.resolveAlpha(effects));
        for (int i = 0; i < PARTICLES_PER_ARC; i++) {
            var point = new Vector3d(from).lerp(to, (double) i / PARTICLES_PER_ARC);
            EffectsUtils.render(EffectSlot.Path, effects, point, null, 1.0f, null, buffer);
        }
    }
}
