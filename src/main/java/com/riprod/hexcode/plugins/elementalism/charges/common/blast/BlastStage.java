package com.riprod.hexcode.plugins.elementalism.charges.common.blast;

import java.util.List;

import javax.annotation.Nullable;

import org.joml.Vector3d;
import org.joml.Vector3i;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.math.vector.Vector3dUtil;
import com.hypixel.hytale.server.core.entity.ExplosionUtils;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.server.combat.Knockback;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.protection.BlockAction;
import com.riprod.hexcode.core.common.protection.HexProtection;
import com.riprod.hexcode.plugins.elementalism.charges.ElementalStage;
import com.riprod.hexcode.plugins.elementalism.charges.StageBlock;
import com.riprod.hexcode.plugins.elementalism.charges.common.blast.StageDamageSource.Struck;
import com.riprod.hexcode.plugins.elementalism.charges.common.status.StatusStage;
import com.riprod.hexcode.plugins.elementalism.components.assets.StatusAsset;
import com.riprod.hexcode.plugins.elementalism.utils.StatusUtils;
import com.riprod.hexcode.utils.HexRefs;
import com.riprod.hexcode.utils.VelocityUtil;

public class BlastStage extends ElementalStage {
    public static final String TYPE = "Blast";
    public static final BuilderCodec<BlastStage> CODEC;

    protected StageExplosion explosion;
    @Nullable
    protected Knockback knockback;
    private StageExplosion blockSparingExplosion;
    @Nullable
    private String status;
    private float duration = 1f;

    @Override
    public boolean supportsEntity() {
        return true;
    }

    @Override
    public boolean supportsBlock() {
        return true;
    }

    @Override
    public boolean isArea() {
        return true;
    }

    @Override
    public boolean applyEntity(Ref<EntityStore> target, float strength, HexContext ctx,
            CommandBuffer<EntityStore> buffer) {
        var center = EffectsUtils.entityCenter(target, buffer);
        return center != null && detonate(center, ctx, buffer);
    }

    @Override
    public boolean applyBlock(Vector3i block, HexContext ctx, CommandBuffer<EntityStore> buffer) {
        return detonate(EffectsUtils.blockCenter(block), ctx, buffer);
    }

    protected boolean detonate(Vector3d target, HexContext ctx, CommandBuffer<EntityStore> buffer) {
        var world = buffer.getExternalData().getWorld();
        var spareBlocks = this.explosion.breaksBlocks() && !HexProtection.canModifyBlock(world, ctx.getRootRef(),
                buffer, Vector3dUtil.toVector3i(target), BlockAction.BREAK);
        var blast = spareBlocks ? this.blockSparingExplosion : this.explosion;
        var source = StageDamageSource.of(this, ctx);
        var caster = HexRefs.live(source.caster(), buffer);
        var center = blast.openCenter(target, caster != null ? EffectsUtils.entityCenter(caster, buffer) : null, world);
        ExplosionUtils.performExplosion(source, center, new Rotation3f(), blast, null, buffer,
                world.getChunkStore().getStore());
        var struck = source.struck().stream().filter(victim -> victim.ref().isValid()).toList();
        for (var victim : struck) {
            push(victim.ref(), center, buffer);
            afflict(victim, source.caster(), buffer);
        }
        onStruck(center, struck, ctx, buffer);
        StageBlock.applyAll(this.block, Vector3dUtil.toVector3i(target), ctx, buffer);
        return true;
    }

    protected void onStruck(Vector3d center, List<Struck> struck, HexContext ctx, CommandBuffer<EntityStore> buffer) {
    }

    @Nullable
    protected Vector3d pushVelocity(Ref<EntityStore> victim, Vector3d center, CommandBuffer<EntityStore> buffer) {
        var transform = buffer.getComponent(victim, TransformComponent.getComponentType());
        return this.knockback == null || transform == null ? null
                : this.knockback.calculateVector(center, transform.getPosition());
    }

    private void push(Ref<EntityStore> victim, Vector3d center, CommandBuffer<EntityStore> buffer) {
        var velocity = pushVelocity(victim, center, buffer);
        if (velocity != null) {
            VelocityUtil.knockback(victim, velocity, this.knockback.getVelocityType(),
                    this.knockback.getVelocityConfig(), this.knockback.getDuration(), buffer);
        }
    }

    private void afflict(Struck victim, @Nullable Ref<EntityStore> caster, CommandBuffer<EntityStore> buffer) {
        if (this.status != null) {
            StatusUtils.applyEntity(victim.ref(), this.status, this.duration * victim.strength(), caster, buffer);
        }
    }

    static {
        CODEC = BuilderCodec.builder(BlastStage.class, BlastStage::new, ElementalStage.BASE_CODEC)
                .append(new KeyedCodec<>("Explosion", StageExplosion.CODEC),
                        (t, v) -> t.explosion = v, t -> t.explosion)
                .addValidator(Validators.nonNull())
                .documentation("Engine explosion run at the target: radii, damage, damage cause, block drops and the tool that breaks blocks. EntityDamage must be above 0 to hit anyone. Its own Knockback also moves protected targets, use the stage's Knockback instead")
                .add()
                .append(new KeyedCodec<>("Knockback", Knockback.CODEC),
                        (t, v) -> t.knockback = v, t -> t.knockback)
                .documentation("Push given to every entity the explosion hit, calculated from the center. A Radial Angle of 180 pulls inward")
                .add()
                .append(new KeyedCodec<>("Status", Codec.STRING),
                        (t, v) -> t.status = v, t -> t.status)
                .addValidator(StatusAsset.VALIDATOR_CACHE.getValidator())
                .addValidator(StatusStage.VISIBLE_STATUS)
                .documentation("Status applied to every entity the explosion hit. Hidden statuses are rejected")
                .add()
                .<Float>append(new KeyedCodec<>("Duration", Codec.FLOAT),
                        (t, v) -> t.duration = v, t -> t.duration)
                .addValidator(Validators.greaterThan(0.0f))
                .documentation("Seconds of the status")
                .add()
                .afterDecode(t -> t.blockSparingExplosion = t.explosion != null ? t.explosion.sparingBlocks() : null)
                .build();
    }
}
