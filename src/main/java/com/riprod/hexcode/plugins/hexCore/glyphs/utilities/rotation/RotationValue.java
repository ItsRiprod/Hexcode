package com.riprod.hexcode.plugins.hexCore.glyphs.utilities.rotation;

import org.joml.Vector3d;
import org.joml.Vector3i;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.math.vector.Vector3dUtil;
import com.hypixel.hytale.protocol.ChangeVelocityType;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.splitvelocity.VelocityConfig;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.glyphs.variables.BlockVar;
import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.core.common.construct.component.HexEffectsComponent;
import com.riprod.hexcode.core.common.construct.component.HexStatus;
import com.riprod.hexcode.core.common.construct.system.HexConstructSpawner;
import com.riprod.hexcode.core.common.execution.cast.component.VolatilityComponent;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.variables.EntityVar;
import com.riprod.hexcode.core.common.glyphs.variables.HexVar;
import com.riprod.hexcode.core.common.glyphs.variables.NumberVar;
import com.riprod.hexcode.core.common.glyphs.variables.RotationVar;
import com.riprod.hexcode.core.common.protection.HexProtection;
import com.riprod.hexcode.plugins.hexCore.glyphs.utilities.rotation.components.RotationState;
import com.riprod.hexcode.plugins.hexCore.glyphs.utilities.rotation.utils.RotationUtils;
import com.riprod.hexcode.utils.BlockUtils;
import com.riprod.hexcode.utils.HexVarUtil;
import com.riprod.hexcode.utils.VelocityUtil;

public class RotationValue extends GlyphAsset {
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    public static final String TYPE = "Rotation";

    private float rollHoldSeconds = 10.0f;
    private float playerVolatilityCost = 2.0f;

    public static final BuilderCodec<RotationValue> CODEC = BuilderCodec
            .builder(RotationValue.class, RotationValue::new, GlyphAsset.ABSTRACT_CODEC)
            .append(new KeyedCodec<>("RollHoldSeconds", Codec.FLOAT, true),
                    (c, v) -> c.rollHoldSeconds = v, c -> c.rollHoldSeconds)
            .add()
            .append(new KeyedCodec<>("PlayerVolatilityCost", Codec.FLOAT, true),
                    (c, v) -> c.playerVolatilityCost = v, c -> c.playerVolatilityCost)
            .add()
            .build();

    private HexVar compute(Glyph glyph, HexContext hexContext) {
        HexVar xVar = glyph.readSlot(RotationValueSlots.X, hexContext, new NumberVar(0));
        HexVar yVar = glyph.readSlot(RotationValueSlots.Y, hexContext, new NumberVar(0));
        HexVar zVar = glyph.readSlot(RotationValueSlots.Z, hexContext, new NumberVar(0));

        var accessor = hexContext.getAccessor();
        return new RotationVar(new Rotation3f(
                xVar.rotation(accessor).x,
                yVar.rotation(accessor).y,
                zVar.rotation(accessor).z));
    }

    @Override
    public HexVar readValue(Glyph glyph, HexContext hexContext) {
        HexVar self = hexContext.getOwnVariable(glyph.getId());

        if (self != null) {
            return self;
        }

        return compute(glyph, hexContext);
    }

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        var target = glyph.hasLinks(RotationValueSlots.TARGET)
                ? glyph.readSlot(RotationValueSlots.TARGET, hexContext)
                : null;
        HexVar result = compute(glyph, hexContext);

        if (result != null) {
            glyph.writeOutput(result, hexContext);
        }

        if (target != null && result instanceof RotationVar rotVar && rotVar.getValue() != null) {
            if (target instanceof EntityVar entityVar) {
                applyToEntity(entityVar, rotVar.getValue(), glyph, hexContext);
            } else {
                var block = HexVarUtil.blockPosition(target, hexContext.getAccessor());
                if (block != null) {
                    applyToBlock(block, rotVar.getValue(), glyph, hexContext);
                } else {
                    EffectsUtils.fizzle(glyph, hexContext, target, "The target must be an entity or a place");
                }
            }
        }

        if (!hexContext.isHeld()) {
            HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
        }
    }

    private void applyToEntity(EntityVar entityVar, Rotation3f rotation, Glyph glyph,
            HexContext hexContext) {
        CommandBuffer<EntityStore> accessor = hexContext.getAccessor();
        Ref<EntityStore> ref = entityVar.getRef(accessor);
        if (ref == null || !ref.isValid())
            return;

        World world = accessor.getExternalData().getWorld();
        Ref<EntityStore> caster = hexContext.getRootRef();
        if (!HexProtection.canAffectEntity(world, caster, accessor, ref)) {
            EffectsUtils.fizzle(glyph, hexContext, entityVar, "This target is protected");
            return;
        }

        if (VelocityUtil.isPhysicsTicked(ref, accessor)) {
            applyToPhysicsBody(ref, rotation, accessor);
            return;
        }

        try {
            HeadRotation hr = accessor.getComponent(ref, HeadRotation.getComponentType());
            float priorRoll = hr != null ? hr.getRotation().roll() : 0.0f;

            if (!RotationUtils.applyExact(ref, rotation, accessor))
                return;

            chargePlayerCost(ref, hexContext);
            trackRollRestore(ref, rotation, priorRoll, glyph, hexContext);
        } catch (Exception e) {
            LOGGER.atWarning().log("rotation glyph: could not rotate entity: %s", e.getMessage());
        }
    }

    private void chargePlayerCost(Ref<EntityStore> ref, HexContext hexContext) {
        CommandBuffer<EntityStore> accessor = hexContext.getAccessor();
        if (accessor.getComponent(ref, Player.getComponentType()) == null)
            return;
        hexContext.consumeVolatility(playerVolatilityCost);
    }

    private void trackRollRestore(Ref<EntityStore> ref, Rotation3f applied, float priorRoll,
            Glyph glyph, HexContext hexContext) {
        CommandBuffer<EntityStore> accessor = hexContext.getAccessor();
        if (accessor.getComponent(ref, PlayerRef.getComponentType()) == null)
            return;
        if (Math.abs(applied.roll()) <= RotationUtils.EPSILON_RADIANS)
            return;

        RotationState existing = findRollRestore(ref, accessor);
        if (existing != null) {
            existing.setRemainingSeconds(rollHoldSeconds);
            return;
        }

        if (HexConstructSpawner.hasPendingApply(accessor, ref, TYPE))
            return;

        var holder = glyph.hasLinks(Glyph.NEXT_SLOT) ? hexContext.branch() : hexContext;
        HexConstructSpawner.applyWithState(accessor, ref, holder, glyph, TYPE,
                new RotationState(priorRoll, rollHoldSeconds));
    }

    private static RotationState findRollRestore(Ref<EntityStore> ref,
            CommandBuffer<EntityStore> accessor) {
        HexEffectsComponent effects = accessor.getComponent(ref,
                HexEffectsComponent.getComponentType());
        if (effects == null)
            return null;

        for (HexStatus<?> status : effects.getEffects().values()) {
            if (status != null && TYPE.equals(status.getHandlerId())
                    && status.getState() instanceof RotationState rotationState) {
                return rotationState;
            }
        }
        return null;
    }

    private void applyToPhysicsBody(Ref<EntityStore> ref, Rotation3f rotation,
            CommandBuffer<EntityStore> accessor) {
        var transform = accessor.getComponent(ref, TransformComponent.getComponentType());
        if (transform == null)
            return;
        transform.setRotation(rotation);
        accessor.getComponent(ref, HeadRotation.getComponentType()).setRotation(rotation);

        if (!VelocityUtil.facesVelocity(ref, accessor))
            return;
        var velocity = VelocityUtil.currentVelocity(ref, accessor);
        if (velocity.lengthSquared() == 0.0)
            return;
        VelocityUtil.applyVelocity(ref,
                Vector3dUtil.setYawPitch(rotation.yaw(), rotation.pitch(), new Vector3d()).mul(velocity.length()),
                ChangeVelocityType.Set, new VelocityConfig(), accessor);
    }

    private void applyToBlock(Vector3i pos, Rotation3f rotation, Glyph glyph, HexContext hexContext) {
        try {
            BlockUtils.rotateBlock(new Vector3i(pos), rotation, hexContext, glyph);
        } catch (Exception e) {
            EffectsUtils.fizzle(glyph, hexContext, new BlockVar(pos), e);
        }
    }
}
