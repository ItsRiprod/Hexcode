package com.riprod.hexcode.plugins.elementalism.utils;

import javax.annotation.Nullable;

import java.util.ArrayList;

import org.joml.Vector3i;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.variables.EntityVar;
import com.riprod.hexcode.core.common.glyphs.variables.HexVar;
import com.riprod.hexcode.plugins.elementalism.charges.ElementalStage;
import com.riprod.hexcode.plugins.elementalism.components.assets.ElementAsset;
import com.riprod.hexcode.plugins.elementalism.components.assets.ElementStages;
import com.riprod.hexcode.plugins.elementalism.components.hexes.ElementalComponent;
import com.riprod.hexcode.plugins.elementalism.events.ElementReclaimEvent;
import com.riprod.hexcode.utils.HexVarUtil;
import com.riprod.hexcode.utils.LogScopes;

import it.unimi.dsi.fastutil.objects.Object2FloatMap;

public final class DischargeUtils {
    private static final HytaleLogger LOGGER = HytaleLogger.get(LogScopes.ELEMENT);

    private DischargeUtils() {
    }

    public static void discharge(Object2FloatMap<String> charges, @Nullable HexVar target, HexContext ctx,
            CommandBuffer<EntityStore> buffer) {
        var entity = entityOf(target, buffer);
        var block = entity == null ? HexVarUtil.blockPosition(target, buffer) : null;
        for (var entry : charges.object2FloatEntrySet()) {
            discharge(entry.getKey(), entry.getFloatValue(), entity, block, ctx, buffer);
        }
    }

    public static void reclaim(Object2FloatMap<String> charges, HexContext ctx, CommandBuffer<EntityStore> buffer) {
        for (var entry : charges.object2FloatEntrySet()) {
            reclaim(ctx, entry.getKey(), entry.getFloatValue(), buffer);
        }
    }

    private static void discharge(String elementId, float charge, @Nullable Ref<EntityStore> entity,
            @Nullable Vector3i block, HexContext ctx, CommandBuffer<EntityStore> buffer) {
        var element = ElementAsset.getAssetMap().getAsset(elementId);
        if (element == null) {
            reclaim(ctx, elementId, charge, buffer);
            return;
        }
        var reached = element.getStages().stageFor(charge);
        var landed = reached != null && land(reached.stage(), entity, block, ctx, buffer);
        LOGGER.atFine().log("Discharged %.2f %s as stage %s on %s, landed=%s", charge, element.getId(),
                reached != null ? reached.stage().getId() : "none", entity != null ? entity : block, landed);
        if (landed) {
            collapse(element, reached, ctx, buffer);
        }
        var leftover = landed ? charge - reached.threshold() : charge;
        reclaim(ctx, element.getId(), leftover, buffer);
    }

    private static boolean land(ElementalStage stage, @Nullable Ref<EntityStore> entity, @Nullable Vector3i block,
            HexContext ctx, CommandBuffer<EntityStore> buffer) {
        try {
            if (entity != null && stage.supportsEntity() && entity.isValid()) {
                return stage.isArea()
                        ? LandingUtils.onArea(stage, entity, buffer, () -> stage.applyEntity(entity, 1f, ctx, buffer))
                        : LandingUtils.onEntity(stage, entity, ctx.getRootRef(), buffer,
                                strength -> stage.applyEntity(entity, strength, ctx, buffer)).landed();
            }
            if (block != null && stage.supportsBlock()) {
                return LandingUtils.onBlock(stage, block, ctx.getRootRef(), buffer,
                        () -> stage.applyBlock(block, ctx, buffer)).landed();
            }
            return false;
        } catch (Exception e) {
            LOGGER.atSevere().withCause(e).log("Stage '%s' failed to discharge: %s", stage.getId(), e.getMessage());
            return false;
        }
    }

    private static void collapse(ElementAsset element, ElementStages.Entry landed, HexContext ctx,
            CommandBuffer<EntityStore> buffer) {
        if (!element.collapses()) {
            return;
        }
        var caught = new ArrayList<HexContext>();
        for (var sibling : ctx.cast().liveBranches()) {
            var charge = sibling.get(ElementalComponent.TYPE).charge(element.getId());
            if (element.getStages().stageFor(charge) == landed) {
                caught.add(sibling);
            }
        }
        for (var sibling : caught) {
            var lost = sibling.get(ElementalComponent.TYPE).forfeit(element.getId());
            reclaim(sibling, element.getId(), lost, buffer);
            sibling.interrupt();
        }
    }

    private static void reclaim(HexContext ctx, String elementId, float charge, CommandBuffer<EntityStore> buffer) {
        var element = ElementAsset.getAssetMap().getAsset(elementId);
        var amount = element != null ? charge * element.getReclaimEfficiency() : charge;
        if (!(amount > 0f)) {
            return;
        }
        LOGGER.atFine().log("Reclaimed %.2f %s", amount, elementId);
        buffer.invoke(new ElementReclaimEvent(ctx.getRootRef(), elementId, amount));
    }

    @Nullable
    private static Ref<EntityStore> entityOf(@Nullable HexVar target, CommandBuffer<EntityStore> buffer) {
        if (!(target instanceof EntityVar entity)) {
            return null;
        }
        var ref = entity.getRef(buffer);
        return ref != null && ref.isValid() ? ref : null;
    }
}
