package com.riprod.hexcode.plugins.elementalism.charges.life.livinghost;

import javax.annotation.Nonnull;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.riprod.hexcode.plugins.elementalism.charges.charging.ChargeInput;
import com.riprod.hexcode.plugins.elementalism.charges.charging.ChargeMethod;

public class LivingHostMethod extends ChargeMethod {
    public static final String TYPE = "LivingHost";
    public static final BuilderCodec<LivingHostMethod> CODEC;

    protected float living;
    protected float other;

    @Override
    public float measure(@Nonnull ChargeInput input) {
        var host = input.host();
        var accessor = input.accessor();
        var creature = accessor.getComponent(host, Player.getComponentType()) != null
                || accessor.getComponent(host, NPCComponent.getComponentType()) != null;
        return creature && accessor.getComponent(host, DeathComponent.getComponentType()) == null ? 1f : 0f;
    }

    @Override
    public float rate(float measured) {
        return measured > 0f ? this.living : this.other;
    }

    static {
        CODEC = BuilderCodec.builder(LivingHostMethod.class, LivingHostMethod::new)
                .appendInherited(new KeyedCodec<>("Living", Codec.FLOAT),
                        (m, v) -> m.living = v, m -> m.living,
                        (m, p) -> m.living = p.living)
                .addValidator(Validators.min(0.0f))
                .documentation("Rate while the host is a living player or NPC")
                .add()
                .appendInherited(new KeyedCodec<>("Other", Codec.FLOAT),
                        (m, v) -> m.other = v, m -> m.other,
                        (m, p) -> m.other = p.other)
                .addValidator(Validators.min(0.0f))
                .documentation("Rate on anything else, a corpse included")
                .add()
                .build();
    }
}
