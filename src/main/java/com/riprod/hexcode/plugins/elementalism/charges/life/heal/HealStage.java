package com.riprod.hexcode.plugins.elementalism.charges.life.heal;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import org.joml.Vector3d;
import org.joml.Vector3i;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.math.vector.Vector3dUtil;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.EntityEffect;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.RemovalBehavior;
import com.hypixel.hytale.server.core.entity.effect.EffectControllerComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.selector.Selector;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.plugins.elementalism.charges.ElementalStage;
import com.riprod.hexcode.plugins.elementalism.charges.StageBlock;
import com.riprod.hexcode.plugins.elementalism.utils.LandingUtils;
import com.riprod.hexcode.utils.TargetFilter;

public class HealStage extends ElementalStage {
    public static final String TYPE = "Heal";
    public static final BuilderCodec<HealStage> CODEC;

    private float heal = 1f;
    private float radius = 0f;
    @Nullable
    private Cleanse cleanse;

    @Override
    public boolean supportsEntity() {
        return true;
    }

    @Override
    public boolean supportsBlock() {
        return isArea() || !this.block.isEmpty();
    }

    @Override
    public boolean isArea() {
        return this.radius > 0f;
    }

    @Override
    public boolean applyEntity(Ref<EntityStore> target, float strength, HexContext ctx,
            CommandBuffer<EntityStore> buffer) {
        if (!isArea()) {
            return mend(target, strength, buffer);
        }
        var center = EffectsUtils.entityCenter(target, buffer);
        return center != null && bloom(center, ctx, buffer);
    }

    @Override
    public boolean applyBlock(Vector3i block, HexContext ctx, CommandBuffer<EntityStore> buffer) {
        return isArea() ? bloom(EffectsUtils.blockCenter(block), ctx, buffer) : mendBlocks(block, ctx, buffer);
    }

    private boolean bloom(Vector3d center, HexContext ctx, CommandBuffer<EntityStore> buffer) {
        var reached = new LinkedHashSet<Ref<EntityStore>>();
        Selector.selectNearbyEntities(buffer, center, this.radius, reached::add,
                ref -> TargetFilter.isSelectable(ref, buffer));
        var landed = false;
        for (var ref : reached) {
            landed |= LandingUtils.onEntity(this, ref, ctx.getRootRef(), buffer,
                    strength -> mend(ref, strength, buffer)).landed();
        }
        return mendBlocks(Vector3dUtil.toVector3i(center), ctx, buffer) || landed;
    }

    private boolean mendBlocks(Vector3i block, HexContext ctx, CommandBuffer<EntityStore> buffer) {
        return StageBlock.applyAll(this.block, block, ctx, buffer);
    }

    private boolean mend(Ref<EntityStore> target, float strength, CommandBuffer<EntityStore> buffer) {
        if (buffer.getComponent(target, DeathComponent.getComponentType()) != null) {
            return false;
        }
        var cleansed = this.cleanse != null && this.cleanse.apply(target, buffer);
        return heal(target, this.heal * strength, buffer) || cleansed;
    }

    private static boolean heal(Ref<EntityStore> target, float amount, CommandBuffer<EntityStore> buffer) {
        var stats = buffer.getComponent(target, EntityStatMap.getComponentType());
        var health = stats != null ? stats.get(DefaultEntityStatTypes.getHealth()) : null;
        if (health == null) {
            return false;
        }
        var before = health.get();
        return stats.addStatValue(DefaultEntityStatTypes.getHealth(), amount) > before;
    }

    private static final class Cleanse {
        private static final BuilderCodec<Cleanse> CODEC = BuilderCodec.builder(Cleanse.class, Cleanse::new)
                .append(new KeyedCodec<>("Debuffs", Codec.BOOLEAN),
                        (c, v) -> c.debuffs = v, c -> c.debuffs)
                .documentation("Whether every active effect marked Debuff is removed")
                .add()
                .append(new KeyedCodec<>("Effects", Codec.STRING_ARRAY),
                        (c, v) -> c.effects = Set.copyOf(List.of(v)), c -> c.effects.toArray(String[]::new))
                .addValidator(Validators.nonNull())
                .addValidator(EntityEffect.VALIDATOR_CACHE.getArrayValidator())
                .documentation("Harmful effects that are removed although they are not marked Debuff")
                .add()
                .build();

        private boolean debuffs = false;
        private Set<String> effects = Set.of();

        private boolean apply(Ref<EntityStore> target, CommandBuffer<EntityStore> buffer) {
            var controller = buffer.getComponent(target, EffectControllerComponent.getComponentType());
            if (controller == null) {
                return false;
            }
            var cleansed = false;
            for (var index : controller.getActiveEffectIndexes()) {
                var effect = EntityEffect.getAssetMap().getAsset(index);
                if (effect != null && (this.debuffs && effect.isDebuff() || this.effects.contains(effect.getId()))) {
                    controller.removeEffect(target, index, RemovalBehavior.COMPLETE, buffer);
                    cleansed = true;
                }
            }
            return cleansed;
        }
    }

    static {
        CODEC = BuilderCodec.builder(HealStage.class, HealStage::new, ElementalStage.BASE_CODEC)
                .<Float>append(new KeyedCodec<>("Heal", Codec.FLOAT),
                        (t, v) -> t.heal = v, t -> t.heal)
                .addValidator(Validators.greaterThan(0.0f))
                .documentation("Health restored to every entity the stage reaches")
                .add()
                .<Float>append(new KeyedCodec<>("Radius", Codec.FLOAT),
                        (t, v) -> t.radius = v, t -> t.radius)
                .addValidator(Validators.min(0.0f))
                .documentation("Radius in blocks in which every living entity is healed. 0 heals only the target")
                .add()
                .append(new KeyedCodec<>("Cleanse", Cleanse.CODEC),
                        (t, v) -> t.cleanse = v, t -> t.cleanse)
                .documentation("Effects removed from every entity the stage reaches")
                .add()
                .build();
    }
}
