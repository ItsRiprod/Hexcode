package com.riprod.hexcode.plugins.elementalism.charges.charging;

import javax.annotation.Nonnull;

import com.hypixel.hytale.codec.lookup.CodecMapCodec;

public abstract class ChargeMethod {
    public static final CodecMapCodec<ChargeMethod> CODEC = new CodecMapCodec<>("Type");

    public abstract float measure(@Nonnull ChargeInput input);

    public abstract float rate(float measured);
}
