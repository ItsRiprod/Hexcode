package com.riprod.hexcode.plugins.elementalism.elements.voidElement;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.riprod.hexcode.plugins.elementalism.tier.ElementalTier;

public class ConvergeTier extends ElementalTier {
    public static final String TYPE = "Converge";
    public static final BuilderCodec<ConvergeTier> CODEC;

    @Override
    public boolean supportsEntity() {
        return true;
    }

    @Override
    public boolean supportsBlock() {
        return true;
    }

    static {
        CODEC = BuilderCodec.builder(ConvergeTier.class, ConvergeTier::new, ElementalTier.BASE_CODEC)
                .build();
    }
}
