package com.riprod.hexcode.plugins.elementalism.charges.life.repair;

import org.joml.Vector3i;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.server.core.modules.blockhealth.BlockHealth;
import com.hypixel.hytale.server.core.modules.blockhealth.BlockHealthSection;
import com.hypixel.hytale.server.core.modules.time.TimeResource;
import com.hypixel.hytale.server.core.universe.world.chunk.section.ChunkSection;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.protection.BlockAction;
import com.riprod.hexcode.core.common.protection.HexProtection;
import com.riprod.hexcode.plugins.elementalism.charges.StageBlock;
import com.riprod.hexcode.utils.BlockAccess;
import com.riprod.hexcode.utils.BlockUtils;

public class RepairBlock extends StageBlock {
    public static final String TYPE = "Repair";
    public static final BuilderCodec<RepairBlock> CODEC;

    private static final float DAMAGE_LEFT_TO_REGENERATION = 0.01f;

    private float amount = 1f;
    private float radius = 0f;
    private boolean clearFragility = false;

    @Override
    public boolean apply(Vector3i block, HexContext ctx, CommandBuffer<EntityStore> buffer, Runnable settled) {
        var cursor = new BlockAccess.Cursor(buffer.getExternalData().getWorld());
        var changed = false;
        for (var position : BlockUtils.blocksInSphere(cursor.world(), block, this.radius)) {
            changed |= repair(cursor, position, ctx, buffer);
        }
        if (changed) {
            settled.run();
        }
        return changed;
    }

    private boolean repair(BlockAccess.Cursor cursor, Vector3i position, HexContext ctx,
            CommandBuffer<EntityStore> buffer) {
        cursor.set(position);
        if (cursor.sectionRef() == null) {
            return false;
        }
        var chunkStore = cursor.chunkStore().getStore();
        var blockHealth = chunkStore.getComponent(cursor.sectionRef(), BlockHealthSection.getComponentType());
        var index = ChunkUtil.indexBlock(position.x, position.y, position.z);
        var missing = BlockHealth.FULL_HEALTH - blockHealth.getHealth(index);
        var cracked = missing > DAMAGE_LEFT_TO_REGENERATION;
        var fragile = this.clearFragility && blockHealth.isFragile(index);
        if (!cracked && !fragile || !HexProtection.canModifyBlock(cursor.world(), ctx.getRootRef(), buffer,
                new Vector3i(position), BlockAction.PLACE)) {
            return false;
        }
        if (cracked) {
            var restored = Math.min(missing * this.amount, missing - DAMAGE_LEFT_TO_REGENERATION);
            blockHealth.damage(index, -restored, buffer.getResource(TimeResource.getResourceType()).getNow());
        }
        if (fragile) {
            blockHealth.clearFragility(index);
        }
        chunkStore.getComponent(cursor.sectionRef(), ChunkSection.getComponentType()).markNeedsSaving();
        return true;
    }

    static {
        CODEC = BuilderCodec.builder(RepairBlock.class, RepairBlock::new)
                .<Float>append(new KeyedCodec<>("Amount", Codec.FLOAT),
                        (b, v) -> b.amount = v, b -> b.amount)
                .addValidator(Validators.greaterThan(0.0f))
                .addValidator(Validators.max(1.0f))
                .documentation("Share of the block's damage that is repaired. 1 repairs all of it")
                .add()
                .<Float>append(new KeyedCodec<>("Radius", Codec.FLOAT),
                        (b, v) -> b.radius = v, b -> b.radius)
                .addValidator(Validators.min(0.0f))
                .documentation("Radius in blocks around the target. 0 repairs only the target block")
                .add()
                .append(new KeyedCodec<>("ClearFragility", Codec.BOOLEAN),
                        (b, v) -> b.clearFragility = v, b -> b.clearFragility)
                .documentation("Whether fragile blocks, which break at the first hit, become solid")
                .add()
                .build();
    }
}
