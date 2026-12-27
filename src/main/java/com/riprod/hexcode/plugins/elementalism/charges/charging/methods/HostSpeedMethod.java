package com.riprod.hexcode.plugins.elementalism.charges.charging.methods;

import javax.annotation.Nonnull;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.riprod.hexcode.plugins.elementalism.charges.charging.ChargeInput;
import com.riprod.hexcode.plugins.elementalism.charges.charging.ChargeMethod;
import com.riprod.hexcode.utils.VelocityUtil;

public class HostSpeedMethod extends ChargeMethod {
    public static final String TYPE = "HostSpeed";
    public static final BuilderCodec<HostSpeedMethod> CODEC;

    protected float still;
    protected float moving;
    protected float fullSpeed = 1.0f;

    @Override
    public float measure(@Nonnull ChargeInput input) {
        return (float) VelocityUtil.currentVelocity(input.host(), input.accessor()).length();
    }

    @Override
    public float rate(float measured) {
        return this.still + (this.moving - this.still) * Math.min(1f, measured / this.fullSpeed);
    }

    static {
        CODEC = BuilderCodec.builder(HostSpeedMethod.class, HostSpeedMethod::new)
                .appendInherited(new KeyedCodec<>("Still", Codec.FLOAT),
                        (m, v) -> m.still = v, m -> m.still,
                        (m, p) -> m.still = p.still)
                .addValidator(Validators.min(0.0f))
                .documentation("Rate while the host does not move")
                .add()
                .appendInherited(new KeyedCodec<>("Moving", Codec.FLOAT),
                        (m, v) -> m.moving = v, m -> m.moving,
                        (m, p) -> m.moving = p.moving)
                .addValidator(Validators.min(0.0f))
                .documentation("Rate while the host moves at FullSpeed or faster. Below Still rewards keeping still")
                .add()
                .appendInherited(new KeyedCodec<>("FullSpeed", Codec.FLOAT),
                        (m, v) -> m.fullSpeed = v, m -> m.fullSpeed,
                        (m, p) -> m.fullSpeed = p.fullSpeed)
                .addValidator(Validators.greaterThan(0.0f))
                .documentation("Blocks per second at which the rate reaches Moving")
                .add()
                .build();
    }
}
