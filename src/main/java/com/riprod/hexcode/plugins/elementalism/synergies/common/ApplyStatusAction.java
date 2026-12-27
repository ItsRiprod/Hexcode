package com.riprod.hexcode.plugins.elementalism.synergies.common;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.riprod.hexcode.plugins.elementalism.components.assets.StatusAsset;
import com.riprod.hexcode.plugins.elementalism.synergies.actions.SynergyAction;
import com.riprod.hexcode.plugins.elementalism.synergies.actions.SynergyContext;
import com.riprod.hexcode.plugins.elementalism.utils.StatusUtils;

public final class ApplyStatusAction implements SynergyAction {
    public static final String TYPE = "ApplyStatus";
    public static final BuilderCodec<ApplyStatusAction> CODEC;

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
    public void apply(SynergyContext context) {
        var seconds = this.duration * context.strength();
        if (context.entity() != null) {
            StatusUtils.applyEntity(context.entity(), this.status, seconds, context.caster(), context.buffer());
        } else {
            StatusUtils.applyBlock(context.buffer().getExternalData().getWorld(), context.block(), this.status,
                    seconds);
        }
    }

    static {
        CODEC = BuilderCodec.builder(ApplyStatusAction.class, ApplyStatusAction::new)
                .append(new KeyedCodec<>("Status", Codec.STRING),
                        (a, v) -> a.status = v, a -> a.status)
                .addValidator(Validators.nonNull())
                .addValidator(StatusAsset.VALIDATOR_CACHE.getValidator())
                .documentation("Status added to the target, Hidden ones included")
                .add()
                .<Float>append(new KeyedCodec<>("Duration", Codec.FLOAT),
                        (a, v) -> a.duration = v, a -> a.duration)
                .addValidator(Validators.greaterThan(0.0f))
                .documentation("Seconds of the status, multiplied by the total strength of the hit")
                .add()
                .build();
    }
}
