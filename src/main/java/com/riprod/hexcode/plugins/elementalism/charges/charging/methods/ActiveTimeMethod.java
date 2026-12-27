package com.riprod.hexcode.plugins.elementalism.charges.charging.methods;

import javax.annotation.Nonnull;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.riprod.hexcode.plugins.elementalism.charges.charging.ChargeInput;
import com.riprod.hexcode.plugins.elementalism.charges.charging.ChargeMethod;

public class ActiveTimeMethod extends ChargeMethod {
    public static final String TYPE = "ActiveTime";
    public static final BuilderCodec<ActiveTimeMethod> CODEC;

    protected float start;
    protected float slope;

    @Override
    public float measure(@Nonnull ChargeInput input) {
        return input.elapsed();
    }

    @Override
    public float rate(float measured) {
        return this.start - this.slope * measured;
    }

    static {
        CODEC = BuilderCodec.builder(ActiveTimeMethod.class, ActiveTimeMethod::new)
                .appendInherited(new KeyedCodec<>("Start", Codec.FLOAT),
                        (m, v) -> m.start = v, m -> m.start,
                        (m, p) -> m.start = p.start)
                .addValidator(Validators.min(0.0f))
                .documentation("Rate when the element first becomes active on the branch")
                .add()
                .appendInherited(new KeyedCodec<>("Slope", Codec.FLOAT),
                        (m, v) -> m.slope = v, m -> m.slope,
                        (m, p) -> m.slope = p.slope)
                .addValidator(Validators.min(0.0f))
                .documentation("Rate lost for every second the element stays active. Past Start / Slope seconds the rate turns negative and the charge burns out")
                .add()
                .build();
    }
}
