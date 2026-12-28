package com.riprod.hexcode.plugins.elementalism.charges.common.status;

import org.joml.Vector3i;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.schema.SchemaContext;
import com.hypixel.hytale.codec.schema.config.Schema;
import com.hypixel.hytale.codec.validation.ValidationResults;
import com.hypixel.hytale.codec.validation.Validator;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.protection.HexProtection;
import com.riprod.hexcode.plugins.elementalism.charges.ElementalStage;
import com.riprod.hexcode.plugins.elementalism.charges.StageBlock;
import com.riprod.hexcode.plugins.elementalism.components.assets.StatusAsset;
import com.riprod.hexcode.plugins.elementalism.utils.StatusUtils;

public class StatusStage extends ElementalStage {
    public static final String TYPE = "Status";
    public static final Validator<String> VISIBLE_STATUS = new VisibleStatusValidator();
    public static final BuilderCodec<StatusStage> CODEC;

    private String status;
    private float duration = 1f;
    private boolean helpful = false;

    @Override
    public boolean supportsEntity() {
        return true;
    }

    @Override
    public boolean supportsBlock() {
        return true;
    }

    @Override
    public boolean applyEntity(Ref<EntityStore> target, float strength, HexContext ctx,
            CommandBuffer<EntityStore> buffer) {
        var caster = ctx.getRootRef();
        if (!this.helpful
                && !HexProtection.canAffectEntity(buffer.getExternalData().getWorld(), caster, buffer, target)) {
            return false;
        }
        return StatusUtils.applyEntity(target, this.status, this.duration * strength,
                caster.isValid() ? caster : null, buffer);
    }

    @Override
    public boolean applyBlock(Vector3i block, HexContext ctx, CommandBuffer<EntityStore> buffer) {
        var world = buffer.getExternalData().getWorld();
        var position = new Vector3i(block);
        if (this.block.isEmpty()) {
            return StatusUtils.applyBlock(world, position, this.status, this.duration);
        }
        return StageBlock.applyAll(this.block, position, ctx, buffer,
                () -> StatusUtils.applyBlock(world, position, this.status, this.duration));
    }

    private static final class VisibleStatusValidator implements Validator<String> {
        @Override
        public void accept(String statusId, ValidationResults results) {
            var status = statusId != null ? StatusAsset.getAssetMap().getAsset(statusId) : null;
            if (status != null && status.isHidden()) {
                results.fail("Status '" + statusId + "' is Hidden and can only be applied by a synergy");
            }
        }

        @Override
        public void updateSchema(SchemaContext context, Schema target) {
        }
    }

    static {
        CODEC = BuilderCodec.builder(StatusStage.class, StatusStage::new, ElementalStage.BASE_CODEC)
                .append(new KeyedCodec<>("Status", Codec.STRING),
                        (t, v) -> t.status = v, t -> t.status)
                .addValidator(Validators.nonNull())
                .addValidator(StatusAsset.VALIDATOR_CACHE.getValidator())
                .addValidator(VISIBLE_STATUS)
                .documentation("Status applied by this stage.")
                .add()
                .<Float>append(new KeyedCodec<>("Duration", Codec.FLOAT),
                        (t, v) -> t.duration = v, t -> t.duration)
                .addValidator(Validators.greaterThan(0.0f))
                .documentation("Seconds of the status. An effect that pulses needs a little more than its last pulse")
                .add()
                .append(new KeyedCodec<>("Helpful", Codec.BOOLEAN),
                        (t, v) -> t.helpful = v, t -> t.helpful)
                .documentation("Whether the status also reaches targets the caster may not harm")
                .add()
                .build();
    }
}
