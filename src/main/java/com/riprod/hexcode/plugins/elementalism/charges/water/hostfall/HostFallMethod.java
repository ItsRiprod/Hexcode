package com.riprod.hexcode.plugins.elementalism.charges.water.hostfall;

import javax.annotation.Nonnull;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.riprod.hexcode.plugins.elementalism.charges.charging.ChargeInput;
import com.riprod.hexcode.plugins.elementalism.charges.charging.ChargeMethod;
import com.riprod.hexcode.utils.VelocityUtil;

public class HostFallMethod extends ChargeMethod {
    public static final String TYPE = "HostFall";
    public static final BuilderCodec<HostFallMethod> CODEC;

    protected float level;
    protected float fall;
    protected float rise;
    protected float fullSpeed = 1.0f;

    @Override
    public float measure(@Nonnull ChargeInput input) {
        var down = (float) -VelocityUtil.currentVelocity(input.host(), input.accessor()).y();
        return Math.clamp(down, -this.fullSpeed, this.fullSpeed);
    }

    @Override
    public float rate(float measured) {
        return this.level + this.fall * Math.max(0f, measured) - this.rise * Math.max(0f, -measured);
    }

    static {
        CODEC = BuilderCodec.builder(HostFallMethod.class, HostFallMethod::new)
                .appendInherited(new KeyedCodec<>("Level", Codec.FLOAT),
                        (m, v) -> m.level = v, m -> m.level,
                        (m, p) -> m.level = p.level)
                .addValidator(Validators.min(0.0f))
                .documentation("Rate while the host is level")
                .add()
                .appendInherited(new KeyedCodec<>("Fall", Codec.FLOAT),
                        (m, v) -> m.fall = v, m -> m.fall,
                        (m, p) -> m.fall = p.fall)
                .addValidator(Validators.min(0.0f))
                .documentation("Rate gained for each block per second the host falls")
                .add()
                .appendInherited(new KeyedCodec<>("Rise", Codec.FLOAT),
                        (m, v) -> m.rise = v, m -> m.rise,
                        (m, p) -> m.rise = p.rise)
                .addValidator(Validators.min(0.0f))
                .documentation("Rate lost for each block per second the host climbs")
                .add()
                .appendInherited(new KeyedCodec<>("FullSpeed", Codec.FLOAT),
                        (m, v) -> m.fullSpeed = v, m -> m.fullSpeed,
                        (m, p) -> m.fullSpeed = p.fullSpeed)
                .addValidator(Validators.greaterThan(0.0f))
                .documentation("Blocks per second, up or down, past which more speed changes nothing")
                .add()
                .build();
    }
}
