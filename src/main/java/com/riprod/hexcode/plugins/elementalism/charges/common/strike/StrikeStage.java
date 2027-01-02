package com.riprod.hexcode.plugins.elementalism.charges.common.strike;

import javax.annotation.Nullable;

import org.joml.Vector3i;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.plugins.elementalism.charges.ElementalStage;
import com.riprod.hexcode.plugins.elementalism.charges.StageBlock;
import com.riprod.hexcode.plugins.elementalism.utils.LandingUtils;

public class StrikeStage extends ElementalStage {
    public static final String TYPE = "Strike";
    public static final BuilderCodec<StrikeStage> CODEC;

    protected float damage = 1f;
    private String damageCause;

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
        return strike(target, this.damage * strength, ctx, buffer);
    }

    @Override
    public boolean applyBlock(Vector3i block, HexContext ctx, CommandBuffer<EntityStore> buffer) {
        return StageBlock.applyAll(this.block, block, ctx, buffer);
    }

    protected boolean strike(Ref<EntityStore> target, float amount, HexContext ctx,
            CommandBuffer<EntityStore> buffer) {
        return LandingUtils.strike(target, this.damageCause, amount, ctx, buffer);
    }

    protected boolean strike(Ref<EntityStore> target, float amount, @Nullable Ref<EntityStore> attacker,
            CommandBuffer<EntityStore> buffer) {
        return LandingUtils.strike(target, this.damageCause, amount, attacker, buffer);
    }

    static {
        CODEC = BuilderCodec.builder(StrikeStage.class, StrikeStage::new, ElementalStage.BASE_CODEC)
                .<Float>append(new KeyedCodec<>("Damage", Codec.FLOAT),
                        (t, v) -> t.damage = v, t -> t.damage)
                .addValidator(Validators.greaterThan(0.0f))
                .documentation("Damage dealt to the entity that is hit")
                .add()
                .append(new KeyedCodec<>("DamageCause", DamageCause.CHILD_ASSET_CODEC),
                        (t, v) -> t.damageCause = v, t -> t.damageCause)
                .addValidator(Validators.nonNull())
                .addValidator(DamageCause.VALIDATOR_CACHE.getValidator())
                .documentation("Damage cause of the hit, attributed to the caster")
                .add()
                .build();
    }
}
