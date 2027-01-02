package com.riprod.hexcode.plugins.elementalism.utils;

import java.util.function.BooleanSupplier;

import javax.annotation.Nullable;

import org.joml.Vector3d;
import org.joml.Vector3i;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageSystems;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.core.common.effects.registry.GlyphEffects;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.plugins.elementalism.charges.ElementalStage;
import com.riprod.hexcode.plugins.elementalism.utils.SynergyUtils.Match;
import com.riprod.hexcode.plugins.elementalism.utils.SynergyUtils.Result;
import com.riprod.hexcode.utils.LogScopes;

public final class LandingUtils {
    private static final HytaleLogger LOGGER = HytaleLogger.get(LogScopes.ELEMENT);

    private LandingUtils() {
    }

    @FunctionalInterface
    public interface EntityStrike {
        boolean strike(float strength);
    }

    public record Landing(Result synergies, boolean struck, float strength) {
        public boolean landed() {
            return this.struck || !this.synergies.fired().isEmpty();
        }
    }

    public static Landing onEntity(ElementalStage stage, Ref<EntityStore> target, @Nullable Ref<EntityStore> caster,
            CommandBuffer<EntityStore> buffer, EntityStrike strike) {
        return onEntity(stage, target, caster, buffer, null, strike);
    }

    public static Landing onEntity(ElementalStage stage, Ref<EntityStore> target, @Nullable Ref<EntityStore> caster,
            CommandBuffer<EntityStore> buffer, @Nullable GlyphEffects ownLanding, EntityStrike strike) {
        var match = SynergyUtils.matchEntity(target, stage, caster, buffer);
        var landing = settle(match, () -> strike.strike(match.strength()));
        if (landing.landed()) {
            render(EffectSlot.Entity, entityEffects(stage, landing.synergies(), ownLanding),
                    EffectsUtils.entityCenter(target, buffer), buffer);
        }
        return landing;
    }

    public static Landing onBlock(ElementalStage stage, Vector3i block, @Nullable Ref<EntityStore> caster,
            CommandBuffer<EntityStore> buffer, BooleanSupplier strike) {
        var landing = settle(SynergyUtils.matchBlock(block, stage, caster, buffer), strike);
        if (landing.landed()) {
            render(EffectSlot.Block, landing.synergies().landing(stage), EffectsUtils.blockCenter(block), buffer);
        }
        return landing;
    }

    public static boolean onArea(ElementalStage stage, Ref<EntityStore> target, CommandBuffer<EntityStore> buffer,
            BooleanSupplier strike) {
        var struck = strike.getAsBoolean();
        if (struck) {
            render(EffectSlot.Entity, Result.NONE.landing(stage), EffectsUtils.entityCenter(target, buffer), buffer);
        }
        return struck;
    }

    public static boolean strike(Ref<EntityStore> target, String damageCause, float amount, HexContext ctx,
            CommandBuffer<EntityStore> buffer) {
        var caster = ctx.getRootRef();
        return strike(target, damageCause, amount, caster.isValid() ? caster : null, buffer);
    }

    public static boolean strike(Ref<EntityStore> target, String damageCause, float amount,
            @Nullable Ref<EntityStore> attacker, CommandBuffer<EntityStore> buffer) {
        var cause = DamageCause.getAssetMap().getAsset(damageCause);
        if (cause == null) {
            LOGGER.atSevere().log("Damage cause '%s' is not loaded, the hit deals nothing", damageCause);
            return false;
        }
        var hit = new Damage(attacker != null ? new Damage.EntitySource(attacker) : Damage.NULL_SOURCE, cause, amount);
        DamageSystems.executeDamage(target, buffer, hit);
        return !hit.isCancelled();
    }

    public static boolean strike(Ref<EntityStore> target, String damageCause, float amount, String status,
            float duration, HexContext ctx, CommandBuffer<EntityStore> buffer) {
        if (!strike(target, damageCause, amount, ctx, buffer)) {
            return false;
        }
        var caster = ctx.getRootRef();
        StatusUtils.applyEntity(target, status, duration, caster.isValid() ? caster : null, buffer);
        return true;
    }

    private static GlyphEffects entityEffects(ElementalStage stage, Result synergies,
            @Nullable GlyphEffects ownLanding) {
        if (ownLanding != null) {
            return synergies.over(ownLanding);
        }
        return stage.isArea() ? synergies.reaction(stage) : synergies.landing(stage);
    }

    private static Landing settle(Match match, BooleanSupplier strike) {
        var struck = match.incomingApplies() && strike.getAsBoolean();
        return struck || !match.incomingApplies()
                ? new Landing(SynergyUtils.commit(match), struck, match.strength())
                : new Landing(Result.NONE, false, 1f);
    }

    private static void render(EffectSlot slot, GlyphEffects effects, @Nullable Vector3d position,
            CommandBuffer<EntityStore> buffer) {
        if (position != null) {
            EffectsUtils.render(slot, effects, position, null, 1.0f, null, buffer);
        }
    }
}
