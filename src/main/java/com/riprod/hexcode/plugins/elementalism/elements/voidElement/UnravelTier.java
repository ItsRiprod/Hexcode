package com.riprod.hexcode.plugins.elementalism.elements.voidElement;

import org.joml.Vector3i;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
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

public class UnravelTier extends ElementalTier {
    public static final String TYPE = "Unravel";
    public static final BuilderCodec<UnravelTier> CODEC;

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
        return true;
    }

    @Override
    public boolean applyBlock(Vector3i pos, HexContext ctx, CommandBuffer<EntityStore> buffer) {
        if (pos == null)
            return false;

        var world = ctx.getAccessor().getExternalData().getWorld();

        var blockType = BlockAccess.blockType(world, pos);

        if (!HexProtection.isBlockActionAllowed(world, BlockAction.BREAK, blockType)) {
            EffectsUtils.fizzle(null, ctx, new BlockVar(pos), "Unravel cannot affect a protected block");
            return false;
        }

        var chunkStore = world.getChunkStore();
        var chunkSection = chunkStore.getChunkSectionReferenceAtBlock(pos.x, pos.y, pos.z);
        if (chunkSection == null || !chunkSection.isValid())
            return false;

        var cursor = new BlockAccess.Cursor(world);
        cursor.set(pos);
        return BlockUtils.blockToEntity(cursor, ctx.getRootRef(), ctx.getAccessor());
    }

    static {
        CODEC = BuilderCodec.builder(UnravelTier.class, UnravelTier::new, ElementalTier.BASE_CODEC)
                .build();
    }
}
