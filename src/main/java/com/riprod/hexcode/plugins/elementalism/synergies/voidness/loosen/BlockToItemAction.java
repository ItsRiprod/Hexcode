package com.riprod.hexcode.plugins.elementalism.synergies.voidness.loosen;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.riprod.hexcode.core.common.protection.BlockAction;
import com.riprod.hexcode.core.common.protection.HexProtection;
import com.riprod.hexcode.plugins.elementalism.synergies.actions.SynergyAction;
import com.riprod.hexcode.plugins.elementalism.synergies.actions.SynergyContext;
import com.riprod.hexcode.plugins.elementalism.utils.StatusUtils;
import com.riprod.hexcode.utils.BlockAccess;
import com.riprod.hexcode.utils.BlockUtils;

public final class BlockToItemAction implements SynergyAction {
    public static final String TYPE = "BlockToItem";
    public static final BuilderCodec<BlockToItemAction> CODEC = BuilderCodec
            .builder(BlockToItemAction.class, BlockToItemAction::new)
            .build();

    @Override
    public boolean supportsBlock() {
        return true;
    }

    @Override
    public boolean canApply(SynergyContext context) {
        var world = context.buffer().getExternalData().getWorld();
        var base = BlockAccess.resolveBase(world, context.block());
        var blockType = base != null ? BlockAccess.blockType(world, base) : null;
        return BlockUtils.isBreakable(blockType) && blockType.getItem() != null
                && !StatusUtils.thaws(world, base)
                && HexProtection.canModifyBlock(world, context.caster(), context.buffer(), base, BlockAction.BREAK);
    }

    @Override
    public void apply(SynergyContext context) {
        var cursor = new BlockAccess.Cursor(context.buffer().getExternalData().getWorld());
        cursor.set(BlockAccess.resolveBase(cursor.world(), context.block()));
        BlockUtils.blockToEntity(cursor, context.caster(), context.buffer());
    }
}
