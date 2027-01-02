package com.riprod.hexcode.plugins.elementalism.charges.voidness.vortex;

import java.util.HashSet;

import javax.annotation.Nullable;

import org.joml.Vector3d;
import org.joml.Vector3i;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.EntityEffect;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.OverlapBehavior;
import com.hypixel.hytale.server.core.asset.type.model.config.Model;
import com.hypixel.hytale.server.core.asset.type.model.config.ModelAsset;
import com.hypixel.hytale.server.core.asset.type.soundevent.config.SoundEvent;
import com.hypixel.hytale.server.core.asset.type.soundevent.validator.SoundEventValidators;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.effect.ActiveEntityEffect;
import com.hypixel.hytale.server.core.entity.effect.EffectControllerComponent;
import com.hypixel.hytale.server.core.modules.entity.component.AudioComponent;
import com.hypixel.hytale.server.core.modules.entity.component.Intangible;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.tracker.NetworkId;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.server.combat.Knockback;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.TargetUtil;
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.core.common.effects.registry.GlyphEffects;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.protection.HexProtection;
import com.riprod.hexcode.plugins.elementalism.charges.StageBlock;
import com.riprod.hexcode.plugins.elementalism.charges.common.blast.StageExplosion;
import com.riprod.hexcode.plugins.elementalism.charges.common.strike.StrikeStage;
import com.riprod.hexcode.plugins.elementalism.charges.voidness.vortex.components.VortexComponent;
import com.riprod.hexcode.plugins.elementalism.utils.LandingUtils;
import com.riprod.hexcode.utils.BlockAccess;
import com.riprod.hexcode.utils.HexRefs;
import com.riprod.hexcode.utils.LogScopes;
import com.riprod.hexcode.utils.VelocityUtil;
import com.riprod.hexcode.utils.VfxUtil;

public class VortexStage extends StrikeStage {
    public static final String TYPE = "Vortex";
    public static final BuilderCodec<VortexStage> CODEC;

    private static final HytaleLogger LOGGER = HytaleLogger.get(LogScopes.ELEMENT);
    private static final double HALF_BLOCK = 0.5;
    private static final double CORE_BLOCKS = 1.0;

    private float radius = 6f;
    private float duration = 6f;
    private float beat = 0.5f;
    private String effect;
    @Nullable
    private Knockback pull;
    private float pullEdge = 0.4f;
    @Nullable
    private String loopSound;
    private String fieldId;

    @Override
    public boolean isArea() {
        return true;
    }

    @Override
    public boolean applyEntity(Ref<EntityStore> target, float strength, HexContext ctx,
            CommandBuffer<EntityStore> buffer) {
        var transform = buffer.getComponent(target, TransformComponent.getComponentType());
        return transform != null && open(new Vector3d(transform.getPosition()), ctx, buffer);
    }

    @Override
    public boolean applyBlock(Vector3i block, HexContext ctx, CommandBuffer<EntityStore> buffer) {
        var world = buffer.getExternalData().getWorld();
        if (BlockAccess.sectionRef(world, block) == null) {
            return false;
        }
        var caster = HexRefs.live(ctx.getRootRef(), buffer);
        var cell = StageExplosion.openCenter(EffectsUtils.blockCenter(block),
                caster != null ? EffectsUtils.entityCenter(caster, buffer) : null, world, false);
        var opened = open(new Vector3d(cell).sub(0, HALF_BLOCK, 0), ctx, buffer);
        return StageBlock.applyAll(this.block, block, ctx, buffer) || opened;
    }

    public boolean pulse(VortexComponent vortex, Vector3d center, float dt, CommandBuffer<EntityStore> buffer) {
        var remaining = vortex.age(dt);
        track(vortex, center, remaining, buffer);
        if (!(remaining > 0f)) {
            burst(vortex, buffer);
            EffectsUtils.render(EffectSlot.End, this.fieldId, center, buffer);
            return false;
        }
        if (this.pull != null) {
            drag(vortex, center, buffer);
        }
        if (vortex.beat(dt, this.beat)) {
            EffectsUtils.render(EffectSlot.Hit, this.fieldId, center, buffer);
        }
        return true;
    }

    private boolean open(Vector3d center, HexContext ctx, CommandBuffer<EntityStore> buffer) {
        var field = GlyphEffects.getAssetMap().getAsset(this.fieldId);
        var body = field != null && field.getModel() != null ? ModelAsset.getAssetMap().getAsset(field.getModel())
                : null;
        if (body == null) {
            LOGGER.atSevere().log("Vortex stage '%s' has no Field model, the field cannot open", getId());
            return false;
        }
        var holder = EntityStore.REGISTRY.newHolder();
        holder.addComponent(TransformComponent.getComponentType(), new TransformComponent(center, new Rotation3f()));
        holder.ensureComponent(UUIDComponent.getComponentType());
        holder.addComponent(NetworkId.getComponentType(),
                new NetworkId(buffer.getExternalData().takeNextNetworkId()));
        holder.ensureComponent(EntityStore.REGISTRY.getNonSerializedComponentType());
        holder.ensureComponent(Intangible.getComponentType());
        holder.addComponent(ModelComponent.getComponentType(),
                new ModelComponent(EffectsUtils.inject(Model.createUnitScaleModel(body), field, null)));
        holder.addComponent(VortexComponent.getComponentType(),
                new VortexComponent(getId(), HexRefs.live(ctx.getRootRef(), buffer), this.duration));
        attachLoop(holder);
        buffer.addEntity(holder, AddReason.SPAWN);
        return true;
    }

    private void attachLoop(Holder<EntityStore> holder) {
        var index = this.loopSound != null ? SoundEvent.getAssetMap().getIndex(this.loopSound) : SoundEvent.EMPTY_ID;
        if (index > SoundEvent.EMPTY_ID) {
            var audio = new AudioComponent();
            audio.addSound(index);
            holder.addComponent(AudioComponent.getComponentType(), audio);
        }
    }

    private void burst(VortexComponent vortex, CommandBuffer<EntityStore> buffer) {
        var caster = HexRefs.live(vortex.getCaster(), buffer);
        for (var occupant : vortex.getOccupants().object2FloatEntrySet()) {
            var victim = occupant.getKey();
            if (occupant.getFloatValue() > 0f && victim.isValid()) {
                strike(victim, this.damage * occupant.getFloatValue(), caster, buffer);
            }
        }
    }

    private void drag(VortexComponent vortex, Vector3d center, CommandBuffer<EntityStore> buffer) {
        for (var occupant : vortex.getOccupants().object2FloatEntrySet()) {
            if (occupant.getFloatValue() > 0f && occupant.getKey().isValid()) {
                drag(occupant.getKey(), center, buffer);
            }
        }
    }

    private void drag(Ref<EntityStore> occupant, Vector3d center, CommandBuffer<EntityStore> buffer) {
        var transform = buffer.getComponent(occupant, TransformComponent.getComponentType());
        if (transform == null) {
            return;
        }
        var position = transform.getPosition();
        var distance = Math.hypot(position.x - center.x, position.z - center.z);
        var grip = (1 - (1 - this.pullEdge) * Math.min(1, distance / this.radius))
                * Math.min(1, distance / CORE_BLOCKS);
        if (grip > 0) {
            VelocityUtil.applyVelocity(occupant,
                    this.pull.calculateVector(center, position).mul(grip)
                            .div(VelocityUtil.knockbackScale(occupant, buffer)),
                    this.pull.getVelocityType(), this.pull.getVelocityConfig(), buffer);
        }
    }

    private void track(VortexComponent vortex, Vector3d center, float remaining, CommandBuffer<EntityStore> buffer) {
        var inside = new HashSet<>(TargetUtil.getAllEntitiesInSphere(center, this.radius, buffer));
        var caster = HexRefs.live(vortex.getCaster(), buffer);
        var occupants = vortex.getOccupants();
        occupants.object2FloatEntrySet().removeIf(occupant -> {
            if (inside.contains(occupant.getKey())) {
                return false;
            }
            if (occupant.getFloatValue() > 0f) {
                VfxUtil.removeEffect(buffer, occupant.getKey(), this.effect);
            }
            return true;
        });
        for (var ref : inside) {
            if (!ref.isValid()) {
                continue;
            }
            if (!occupants.containsKey(ref)) {
                occupants.put(ref, admit(ref, caster, remaining, buffer));
            } else if (occupants.getFloat(ref) > 0f && VfxUtil.isEffectRemoved(buffer, ref, this.effect)) {
                afflict(ref, caster, occupants.getFloat(ref), remaining, buffer);
            }
        }
    }

    private float admit(Ref<EntityStore> target, @Nullable Ref<EntityStore> caster, float remaining,
            CommandBuffer<EntityStore> buffer) {
        if (buffer.getComponent(target, EffectControllerComponent.getComponentType()) == null
                || !HexProtection.canAffectEntity(buffer.getExternalData().getWorld(), caster, buffer, target)) {
            return 0f;
        }
        var landing = LandingUtils.onEntity(this, target, caster, buffer,
                strength -> afflict(target, caster, strength, remaining, buffer));
        return landing.struck() ? landing.strength() : 0f;
    }

    private boolean afflict(Ref<EntityStore> target, @Nullable Ref<EntityStore> caster, float strength,
            float remaining, CommandBuffer<EntityStore> buffer) {
        if (!(remaining > 0f)) {
            return true;
        }
        if (!VfxUtil.applyEffect(buffer, target, this.effect, remaining, OverlapBehavior.OVERWRITE, caster)) {
            return false;
        }
        var active = activeEffect(target, buffer);
        if (active == null) {
            LOGGER.atWarning().log("Vortex effect '%s' was applied but is not active, its damage ignores synergy strength %s",
                    this.effect, strength);
            return true;
        }
        active.setDamageMultiplier(strength);
        return true;
    }

    @Nullable
    private ActiveEntityEffect activeEffect(Ref<EntityStore> target, CommandBuffer<EntityStore> buffer) {
        var controller = buffer.getComponent(target, EffectControllerComponent.getComponentType());
        return controller != null
                ? controller.getActiveEffects().get(EntityEffect.getAssetMap().getIndex(this.effect))
                : null;
    }

    static {
        CODEC = BuilderCodec.builder(VortexStage.class, VortexStage::new, StrikeStage.CODEC)
                .<Float>append(new KeyedCodec<>("Radius", Codec.FLOAT),
                        (t, v) -> t.radius = v, t -> t.radius)
                .addValidator(Validators.greaterThan(0.0f))
                .documentation("Radius in blocks of the field around the point it opened at")
                .add()
                .<Float>append(new KeyedCodec<>("Duration", Codec.FLOAT),
                        (t, v) -> t.duration = v, t -> t.duration)
                .addValidator(Validators.greaterThan(0.0f))
                .documentation("Seconds the field stays open. As it closes, every creature it still holds takes Damage times its synergy strength")
                .add()
                .append(new KeyedCodec<>("Effect", Codec.STRING),
                        (t, v) -> t.effect = v, t -> t.effect)
                .addValidator(Validators.nonNull())
                .addValidatorLate(() -> EntityEffect.VALIDATOR_CACHE.getValidator().late())
                .documentation("Entity effect every creature inside the field carries, removed on leaving and gone when the field closes. Its damage is credited to the caster and multiplied by synergy strength")
                .add()
                .append(new KeyedCodec<>("Pull", Knockback.CODEC),
                        (t, v) -> t.pull = v, t -> t.pull)
                .documentation("Velocity given to every creature the field affects on each pulse, calculated from the center. A Radial knockback with Angle 180 drags inward. It is full at the center and falls to PullEdge of it at the rim")
                .add()
                .<Float>append(new KeyedCodec<>("PullEdge", Codec.FLOAT),
                        (t, v) -> t.pullEdge = v, t -> t.pullEdge)
                .addValidator(Validators.range(0.0f, 1.0f))
                .documentation("Share of the Pull left at the rim of the field")
                .add()
                .append(new KeyedCodec<>("LoopSound", Codec.STRING),
                        (t, v) -> t.loopSound = v, t -> t.loopSound)
                .addValidator(SoundEvent.VALIDATOR_CACHE.getValidator())
                .addValidator(SoundEventValidators.LOOPING)
                .addValidator(SoundEventValidators.MONO)
                .documentation("Looping sound event tied to the field, it stops when the field closes")
                .add()
                .append(new KeyedCodec<>("Field", GlyphEffects.CHILD_ASSET_CODEC),
                        (t, v) -> t.fieldId = v, t -> t.fieldId)
                .addValidator(Validators.nonNull())
                .addValidatorLate(() -> GlyphEffects.VALIDATOR_CACHE.getValidator().late())
                .documentation("Effects of the open field: Model is its body, Sustain rides the body, Hit plays every Beat and End plays with the closing hit")
                .add()
                .<Float>append(new KeyedCodec<>("Beat", Codec.FLOAT),
                        (t, v) -> t.beat = v, t -> t.beat)
                .addValidator(Validators.greaterThan(0.0f))
                .documentation("Seconds between two plays of the Field Hit")
                .add()
                .build();
    }
}
