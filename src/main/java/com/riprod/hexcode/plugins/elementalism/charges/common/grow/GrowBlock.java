package com.riprod.hexcode.plugins.elementalism.charges.common.grow;

import java.util.concurrent.ThreadLocalRandom;

import org.joml.Vector3i;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.plugins.elementalism.charges.StageBlock;
import com.riprod.hexcode.plugins.hexCore.glyphs.effects.growth.utils.GrowthUtils;
import com.riprod.hexcode.plugins.hexCore.glyphs.effects.growth.utils.GrowthUtils.Outcome;
import com.riprod.hexcode.utils.BlockAccess;
import com.riprod.hexcode.utils.BlockUtils;

public class GrowBlock extends StageBlock {
    public static final String TYPE = "Grow";
    public static final BuilderCodec<GrowBlock> CODEC;

    private int cropStages = 1;
    private float radius = 0f;
    private String[] vegetation = {};
    private float vegetationChance = 1f;
    private String[] ground = {};

    @Override
    public boolean apply(Vector3i block, HexContext ctx, CommandBuffer<EntityStore> buffer, Runnable settled) {
        var cursor = new BlockAccess.Cursor(buffer.getExternalData().getWorld());
        var changed = false;
        for (var position : BlockUtils.blocksInSphere(cursor.world(), block, this.radius)) {
            changed |= grow(cursor, position, ctx, buffer) == Outcome.GREW;
        }
        if (changed) {
            settled.run();
        }
        return changed;
    }

    private Outcome grow(BlockAccess.Cursor cursor, Vector3i position, HexContext ctx,
            CommandBuffer<EntityStore> buffer) {
        var outcome = GrowthUtils.advanceCrop(cursor.world(), position, this.cropStages, ctx.getRootRef(), buffer);
        if (outcome != Outcome.UNSUITABLE || !GrowthUtils.isGround(cursor.blockType(position), this.ground)
                || ThreadLocalRandom.current().nextFloat() >= this.vegetationChance) {
            return outcome;
        }
        return GrowthUtils.plant(cursor, new Vector3i(position).add(0, 1, 0), this.vegetation, ctx.getRootRef(),
                buffer);
    }

    static {
        CODEC = BuilderCodec.builder(GrowBlock.class, GrowBlock::new)
                .<Integer>append(new KeyedCodec<>("CropStages", Codec.INTEGER),
                        (b, v) -> b.cropStages = v, b -> b.cropStages)
                .addValidator(Validators.min(1))
                .documentation("Growth stages every crop advances")
                .add()
                .<Float>append(new KeyedCodec<>("Radius", Codec.FLOAT),
                        (b, v) -> b.radius = v, b -> b.radius)
                .addValidator(Validators.min(0.0f))
                .documentation("Radius in blocks around the target. 0 grows only the target block")
                .add()
                .append(new KeyedCodec<>("Vegetation", Codec.STRING_ARRAY),
                        (b, v) -> b.vegetation = v, b -> b.vegetation)
                .addValidator(Validators.nonNull())
                .addValidatorLate(() -> BlockType.VALIDATOR_CACHE.getArrayValidator().late())
                .documentation("Plants placed at random on bare Ground blocks. Empty grows crops only")
                .add()
                .<Float>append(new KeyedCodec<>("VegetationChance", Codec.FLOAT),
                        (b, v) -> b.vegetationChance = v, b -> b.vegetationChance)
                .addValidator(Validators.range(0.0f, 1.0f))
                .documentation("Chance for each bare Ground block to get a plant")
                .add()
                .append(new KeyedCodec<>("Ground", Codec.STRING_ARRAY),
                        (b, v) -> b.ground = v, b -> b.ground)
                .addValidator(Validators.nonNull())
                .documentation("Block id prefixes that count as ground for Vegetation")
                .add()
                .build();
    }
}
