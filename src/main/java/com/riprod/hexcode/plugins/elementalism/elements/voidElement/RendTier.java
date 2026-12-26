package com.riprod.hexcode.plugins.elementalism.elements.voidElement;

import org.joml.Vector3i;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageSystems;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.glyphs.variables.BlockVar;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.protection.BlockAction;
import com.riprod.hexcode.core.common.protection.HexProtection;
import com.riprod.hexcode.plugins.elementalism.tier.ElementalTier;
import com.riprod.hexcode.utils.BlockAccess;
import com.riprod.hexcode.utils.BlockUtils;

public class RendTier extends ElementalTier {
    public static final String TYPE = "Rend";
    public static final BuilderCodec<RendTier> CODEC;
    private float damage;
    private float blockDamageScale;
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
    public boolean applyEntity(Ref<EntityStore> target, HexContext ctx, CommandBuffer<EntityStore> buffer) {
        var cause = DamageCause.getAssetMap().getAsset(this.damageCause);
        if (cause != null) {
            DamageSystems.executeDamage(target, buffer, new Damage(damageSource(ctx), cause, this.damage));
        }
        return true;
    }

    @Override
    public boolean applyBlock(Vector3i pos, HexContext ctx, CommandBuffer<EntityStore> buffer) {
        if (pos == null)
            return false;

        var world = ctx.getAccessor().getExternalData().getWorld();

        var blockType = BlockAccess.blockType(world, pos);

        if (!HexProtection.isBlockActionAllowed(world, BlockAction.BREAK, blockType)) {
            EffectsUtils.fizzle(null, ctx, new BlockVar(pos), "Rend cannot break a protected block");
            return false;
        }

        var chunkStore = world.getChunkStore();
        var chunkSection = chunkStore.getChunkSectionReferenceAtBlock(pos.x, pos.y, pos.z);
        if (chunkSection == null || !chunkSection.isValid())
            return false;

        var damageScale = (float) (damage * blockDamageScale);

        var cursor = new BlockAccess.Cursor(world);
        cursor.set(pos);
        return BlockUtils.damageBlock(cursor, ctx.getRootRef(), ctx.getAccessor(), damageScale);
    }

    static {
        CODEC = BuilderCodec.builder(RendTier.class, RendTier::new, ElementalTier.BASE_CODEC)
                .<Float>append(new KeyedCodec<>("Damage", Codec.FLOAT),
                        (t, v) -> t.damage = v, t -> t.damage)
                .addValidator(Validators.min(0.0f))
                .documentation("Damage to the entity being rend")
                .add()
                .<Float>append(new KeyedCodec<>("BlocKDamageScale", Codec.FLOAT),
                        (t, v) -> t.blockDamageScale = v, t -> t.blockDamageScale)
                .addValidator(Validators.min(0.0f))
                .documentation("The scale to damage blocks")
                .add()
                .append(new KeyedCodec<>("DamageCause", DamageCause.CHILD_ASSET_CODEC),
                        (t, v) -> t.damageCause = v, t -> t.damageCause)
                .addValidator(Validators.nonNull())
                .addValidator(DamageCause.VALIDATOR_CACHE.getValidator())
                .documentation("The cause of the damage being applied")
                .add()
                .build();
    }

}
