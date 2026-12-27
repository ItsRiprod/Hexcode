package com.riprod.hexcode.plugins.elementalism.synergies.fire.geyser;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.server.combat.Knockback;
import com.riprod.hexcode.plugins.elementalism.synergies.actions.SynergyAction;
import com.riprod.hexcode.plugins.elementalism.synergies.actions.SynergyContext;
import com.riprod.hexcode.utils.VelocityUtil;

public final class KnockbackAction implements SynergyAction {
    public static final String TYPE = "Knockback";
    public static final BuilderCodec<KnockbackAction> CODEC;

    private Knockback knockback;

    @Override
    public boolean supportsEntity() {
        return true;
    }

    @Override
    public boolean canApply(SynergyContext context) {
        return context.buffer().getComponent(context.entity(), TransformComponent.getComponentType()) != null;
    }

    @Override
    public void apply(SynergyContext context) {
        var buffer = context.buffer();
        var type = TransformComponent.getComponentType();
        var target = buffer.getComponent(context.entity(), type).getPosition();
        var caster = context.caster() != null ? buffer.getComponent(context.caster(), type) : null;
        var source = caster != null ? caster.getPosition() : target;
        VelocityUtil.knockback(context.entity(), this.knockback.calculateVector(source, target),
                this.knockback.getVelocityType(), this.knockback.getVelocityConfig(), this.knockback.getDuration(),
                buffer);
    }

    static {
        CODEC = BuilderCodec.builder(KnockbackAction.class, KnockbackAction::new)
                .append(new KeyedCodec<>("Knockback", Knockback.CODEC),
                        (a, v) -> a.knockback = v, a -> a.knockback)
                .addValidator(Validators.nonNull())
                .documentation("Engine knockback given to the target, calculated from the caster's position")
                .add()
                .build();
    }
}
