package com.riprod.hexcode.plugins.elementalism.glyphs.converge;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import javax.annotation.Nullable;

import org.joml.Vector3d;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import com.hypixel.hytale.server.core.modules.entity.item.ItemComponent;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.selector.Selector;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.server.combat.Knockback;
import com.hypixel.hytale.server.core.modules.physics.component.Velocity;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.variables.EntityVar;
import com.riprod.hexcode.core.common.glyphs.variables.HexVar;
import com.riprod.hexcode.core.common.protection.HexProtection;
import com.riprod.hexcode.plugins.elementalism.components.assets.ElementStageIndex;
import com.riprod.hexcode.plugins.elementalism.utils.LandingUtils;
import com.riprod.hexcode.utils.VelocityUtil;

public class ConvergeGlyph extends GlyphAsset {

    public static final String TYPE = "Converge";

    private String stage;
    private String damageCause;
    private float damage;
    private float radius;
    private Knockback knockback;

    public static final BuilderCodec<ConvergeGlyph> CODEC = BuilderCodec
            .builder(ConvergeGlyph.class, ConvergeGlyph::new, GlyphAsset.ABSTRACT_CODEC)
            .append(new KeyedCodec<>("Stage", Codec.STRING, true),
                    (c, v) -> c.stage = v, c -> c.stage)
            .addValidator(Validators.nonNull())
            .addValidatorLate(() -> ElementStageIndex.VALIDATOR_CACHE.getValidator().late())
            .documentation("Stage the hit counts as for synergies")
            .add()
            .append(new KeyedCodec<>("DamageCause", DamageCause.CHILD_ASSET_CODEC, true),
                    (c, v) -> c.damageCause = v, c -> c.damageCause)
            .addValidator(Validators.nonNull())
            .addValidatorLate(() -> DamageCause.VALIDATOR_CACHE.getValidator().late())
            .add()
            .append(new KeyedCodec<>("Damage", Codec.FLOAT, true),
                    (c, v) -> c.damage = v, c -> c.damage)
            .addValidator(Validators.greaterThanOrEqual(0.0f))
            .documentation("Damage every creature caught takes for each other creature caught")
            .add()
            .append(new KeyedCodec<>("Radius", Codec.FLOAT, true),
                    (c, v) -> c.radius = v, c -> c.radius)
            .addValidator(Validators.greaterThan(0.0f))
            .documentation("Radius in blocks around the target in which creatures and dropped items are caught")
            .add()
            .append(new KeyedCodec<>("Knockback", Knockback.CODEC, true),
                    (c, v) -> c.knockback = v, c -> c.knockback)
            .addValidator(Validators.nonNull())
            .documentation("Push given to everything caught, calculated from the target and scaled by distance. A Radial Angle of 180 pulls inward")
            .add()
            .build();

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        var accessor = hexContext.getAccessor();
        var targetVar = glyph.readSlot(ConvergeGlyphSlots.TARGET, hexContext);
        var center = centerOf(targetVar, accessor);
        if (center != null) {
            converge(center, hexContext, accessor);
        } else {
            EffectsUtils.fizzle(glyph, hexContext, targetVar, "The target must be a creature or a place");
        }
        HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
    }

    @Nullable
    private static Vector3d centerOf(@Nullable HexVar target, CommandBuffer<EntityStore> accessor) {
        if (target instanceof EntityVar entity) {
            var ref = entity.getRef(accessor);
            return ref != null ? EffectsUtils.entityCenter(ref, accessor) : null;
        }
        return target != null ? target.position(accessor) : null;
    }

    private void converge(Vector3d center, HexContext hexContext, CommandBuffer<EntityStore> accessor) {
        var nearby = new ArrayList<Ref<EntityStore>>();
        Selector.selectNearbyEntities(accessor, center, this.radius, nearby::add, null);
        var world = accessor.getExternalData().getWorld();
        var caught = nearby.stream()
                .filter(ref -> accessor.getComponent(ref, EntityStatMap.getComponentType()) != null
                        && HexProtection.canAffectEntity(world, hexContext.getRootRef(), accessor, ref))
                .toList();
        EffectsUtils.render(EffectSlot.Hit, this, hexContext, center, accessor);
        crush(caught, hexContext, accessor);
        for (var victim : caught) {
            pull(victim, center, accessor);
        }
        for (var ref : nearby) {
            if (accessor.getComponent(ref, ItemComponent.getComponentType()) != null) {
                drag(ref, center, accessor);
            }
        }
    }

    private void crush(List<Ref<EntityStore>> caught, HexContext hexContext, CommandBuffer<EntityStore> accessor) {
        var amount = this.damage * (caught.size() - 1);
        if (!(amount > 0f)) {
            return;
        }
        var incoming = Objects.requireNonNull(ElementStageIndex.getStage(this.stage), "Converge stage is not loaded");
        var effects = EffectsUtils.resolve(this, hexContext);
        for (var victim : caught) {
            LandingUtils.onEntity(incoming, victim, hexContext.getRootRef(), accessor, effects,
                    strength -> LandingUtils.strike(victim, this.damageCause, amount * strength, hexContext,
                            accessor));
        }
    }

    private void pull(Ref<EntityStore> victim, Vector3d center, CommandBuffer<EntityStore> accessor) {
        var velocity = pullVelocity(victim, center, accessor);
        if (velocity != null) {
            VelocityUtil.knockback(victim, velocity, this.knockback.getVelocityType(),
                    this.knockback.getVelocityConfig(), this.knockback.getDuration(), accessor);
        }
    }

    private void drag(Ref<EntityStore> item, Vector3d center, CommandBuffer<EntityStore> accessor) {
        var velocity = accessor.getComponent(item, Velocity.getComponentType());
        var pull = pullVelocity(item, center, accessor);
        if (velocity != null && pull != null) {
            velocity.set(pull);
        }
    }

    @Nullable
    private Vector3d pullVelocity(Ref<EntityStore> ref, Vector3d center, CommandBuffer<EntityStore> accessor) {
        var transform = accessor.getComponent(ref, TransformComponent.getComponentType());
        if (transform == null) {
            return null;
        }
        var position = transform.getPosition();
        var reach = Math.hypot(position.x - center.x, position.z - center.z) / this.radius;
        return this.knockback.calculateVector(center, position).mul(reach, 1, reach)
                .div(VelocityUtil.knockbackScale(ref, accessor));
    }
}
