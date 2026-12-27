package com.riprod.hexcode.plugins.elementalism.utils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.annotation.Nullable;

import org.joml.Vector3i;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.effects.registry.GlyphEffects;
import com.riprod.hexcode.plugins.elementalism.charges.ElementalStage;
import com.riprod.hexcode.plugins.elementalism.components.assets.ElementStageIndex;
import com.riprod.hexcode.plugins.elementalism.synergies.Retention;
import com.riprod.hexcode.plugins.elementalism.synergies.SynergyAsset;
import com.riprod.hexcode.plugins.elementalism.synergies.SynergyOutcome;
import com.riprod.hexcode.plugins.elementalism.synergies.actions.SynergyContext;
import com.riprod.hexcode.utils.LogScopes;

public final class SynergyUtils {
    private static final HytaleLogger LOGGER = HytaleLogger.get(LogScopes.ELEMENT);

    private static final Comparator<SynergyAsset> NAMED_FIRST = Comparator
            .comparing((SynergyAsset synergy) -> synergy.getIncoming().getOnly().isEmpty())
            .thenComparing(SynergyAsset::getId, String.CASE_INSENSITIVE_ORDER);

    private SynergyUtils() {
    }

    public record Match(List<SynergyContext> synergies, float strength, boolean incomingApplies) {
    }

    public record Result(List<SynergyAsset> fired, boolean incomingApplies, @Nullable GlyphEffects overrides) {
        public static final Result NONE = new Result(List.of(), true, null);

        public GlyphEffects landing(ElementalStage incoming) {
            return palette(incoming).compose(incoming.getEffects()).compose(this.overrides);
        }

        public GlyphEffects reaction(ElementalStage incoming) {
            return palette(incoming).compose(this.overrides);
        }

        public GlyphEffects over(GlyphEffects landing) {
            return landing.clone().compose(this.overrides);
        }

        private static GlyphEffects palette(ElementalStage incoming) {
            var element = ElementStageIndex.getElement(incoming.getId());
            var base = element != null ? element.getEffects() : null;
            return base != null ? base.palette() : GlyphEffects.empty();
        }
    }

    public static Match matchEntity(Ref<EntityStore> entity, ElementalStage incoming,
            @Nullable Ref<EntityStore> caster, CommandBuffer<EntityStore> buffer) {
        return match(StatusUtils.entityStatuses(entity, buffer), incoming, caster, buffer, entity, null);
    }

    public static Match matchBlock(Vector3i block, ElementalStage incoming, @Nullable Ref<EntityStore> caster,
            CommandBuffer<EntityStore> buffer) {
        return match(StatusUtils.blockStatuses(buffer.getExternalData().getWorld(), block), incoming, caster,
                buffer, null, block);
    }

    public static Result commit(Match match) {
        var fired = new ArrayList<SynergyContext>();
        for (var context : match.synergies()) {
            if (fire(context.withStrength(match.strength()))) {
                fired.add(context);
            }
        }
        var overrides = GlyphEffects.empty();
        for (var context : fired.reversed()) {
            overrides.compose(context.outcome().getEffects());
        }
        return new Result(fired.stream().map(SynergyContext::synergy).toList(), match.incomingApplies(), overrides);
    }

    public static Result preview(SynergyAsset synergy, SynergyOutcome outcome) {
        return new Result(List.of(synergy), outcome.getIncoming() == Retention.KEEP, outcome.getEffects());
    }

    private static Match match(List<String> present, ElementalStage incoming, @Nullable Ref<EntityStore> caster,
            CommandBuffer<EntityStore> buffer, @Nullable Ref<EntityStore> entity, @Nullable Vector3i block) {
        var owner = caster != null && caster.isValid() ? caster : null;
        var matched = new ArrayList<SynergyContext>();
        var strength = 1f;
        var incomingApplies = true;
        for (var synergy : triggeredBy(incoming.getId())) {
            var existing = present.stream().filter(synergy.getExisting()::accepts).toList();
            var context = new SynergyContext(synergy, existing, incoming, owner, 1f, buffer, entity, block);
            var outcome = context.outcome();
            if (existing.isEmpty() || outcome == null || !canFire(context)) {
                continue;
            }
            matched.add(context);
            strength *= outcome.strengthFor(existing.size());
            incomingApplies &= outcome.getIncoming() == Retention.KEEP;
        }
        return new Match(matched, strength, incomingApplies);
    }

    private static List<SynergyAsset> triggeredBy(String stageId) {
        return SynergyAsset.getAssetMap().getAssetMap().values().stream()
                .filter(synergy -> synergy.getIncoming().accepts(stageId)).sorted(NAMED_FIRST).toList();
    }

    private static boolean canFire(SynergyContext context) {
        try {
            for (var action : context.outcome().getActions()) {
                if (!action.canApply(context)) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            LOGGER.atSevere().withCause(e).log("Synergy '%s' failed to match: %s", context.synergy().getId(),
                    e.getMessage());
            return false;
        }
    }

    private static boolean fire(SynergyContext context) {
        try {
            if (context.outcome().getExisting() == Retention.REMOVE) {
                removeExisting(context);
            }
            for (var action : context.outcome().getActions()) {
                action.apply(context);
            }
            return true;
        } catch (Exception e) {
            LOGGER.atSevere().withCause(e).log("Synergy '%s' failed: %s", context.synergy().getId(),
                    e.getMessage());
            return false;
        }
    }

    private static void removeExisting(SynergyContext context) {
        var buffer = context.buffer();
        for (var statusId : context.existing()) {
            if (context.entity() != null) {
                StatusUtils.removeEntity(context.entity(), statusId, buffer);
            } else {
                StatusUtils.removeBlock(buffer.getExternalData().getWorld(), context.block(), statusId);
            }
        }
    }
}
