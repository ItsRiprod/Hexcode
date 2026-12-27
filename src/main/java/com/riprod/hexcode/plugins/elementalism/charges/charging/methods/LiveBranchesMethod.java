package com.riprod.hexcode.plugins.elementalism.charges.charging.methods;

import javax.annotation.Nonnull;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.riprod.hexcode.plugins.elementalism.charges.charging.ChargeInput;
import com.riprod.hexcode.plugins.elementalism.charges.charging.ChargeMethod;

public class LiveBranchesMethod extends ChargeMethod {
    public static final String TYPE = "LiveBranches";
    public static final BuilderCodec<LiveBranchesMethod> CODEC;

    protected float base = 1.0f;
    protected float limit = 1.0f;
    protected float rate = 0.5f;

    @Override
    public float measure(@Nonnull ChargeInput input) {
        return input.branches();
    }

    @Override
    public float rate(float measured) {
        var extra = Math.max(0f, measured - 1f);
        return this.limit + (this.base - this.limit) * (float) Math.pow(this.rate, extra);
    }

    static {
        CODEC = BuilderCodec.builder(LiveBranchesMethod.class, LiveBranchesMethod::new)
                .appendInherited(new KeyedCodec<>("Base", Codec.FLOAT),
                        (m, v) -> m.base = v, m -> m.base,
                        (m, p) -> m.base = p.base)
                .addValidator(Validators.min(0.0f))
                .documentation("Rate while this is the only live branch charging the element")
                .add()
                .appendInherited(new KeyedCodec<>("Limit", Codec.FLOAT),
                        (m, v) -> m.limit = v, m -> m.limit,
                        (m, p) -> m.limit = p.limit)
                .addValidator(Validators.min(0.0f))
                .documentation("Rate approached as live branches grow. Below Base decays, above Base grows")
                .add()
                .appendInherited(new KeyedCodec<>("Rate", Codec.FLOAT),
                        (m, v) -> m.rate = v, m -> m.rate,
                        (m, p) -> m.rate = p.rate)
                .addValidator(Validators.range(0.0f, 1.0f))
                .documentation("Fraction of the remaining gap to Limit kept per extra branch. Lower reaches Limit sooner")
                .add()
                .build();
    }
}
