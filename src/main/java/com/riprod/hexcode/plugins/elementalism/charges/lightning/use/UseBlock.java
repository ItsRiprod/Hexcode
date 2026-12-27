package com.riprod.hexcode.plugins.elementalism.charges.lightning.use;

import org.joml.Vector3i;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.plugins.elementalism.charges.StageBlock;
import com.riprod.hexcode.utils.UseInteractionUtils;

public class UseBlock extends StageBlock {
    public static final String TYPE = "Use";
    public static final BuilderCodec<UseBlock> CODEC = BuilderCodec.builder(UseBlock.class, UseBlock::new).build();

    @Override
    public boolean apply(Vector3i block, HexContext ctx, CommandBuffer<EntityStore> buffer, Runnable settled) {
        return UseInteractionUtils.useBlock(buffer, ctx.getRootRef(), buffer.getExternalData().getWorld(), block,
                settled) == UseInteractionUtils.Outcome.STARTED;
    }
}
