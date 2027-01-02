package com.riprod.hexcode.plugins.elementalism.charges.common.blast;

import java.util.Arrays;
import java.util.Comparator;

import javax.annotation.Nullable;

import org.bson.BsonBoolean;
import org.bson.BsonDocument;
import org.joml.Vector3d;
import org.joml.Vector3i;

import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.math.vector.Vector3dUtil;
import com.hypixel.hytale.math.vector.Vector3iUtil;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.entity.ExplosionConfig;
import com.hypixel.hytale.server.core.universe.world.World;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.utils.BlockAccess;

public class StageExplosion extends ExplosionConfig {
    public static final BuilderCodec<StageExplosion> CODEC = BuilderCodec
            .builder(StageExplosion.class, StageExplosion::new, ExplosionConfig.CODEC)
            .build();

    public boolean breaksBlocks() {
        return this.damageBlocks;
    }

    public StageExplosion sparingBlocks() {
        return CODEC.decodeAndInherit(new BsonDocument("DamageBlocks", BsonBoolean.FALSE), this, new ExtraInfo());
    }

    public Vector3d openCenter(Vector3d target, @Nullable Vector3d caster, World world) {
        return openCenter(target, caster, world, this.damageBlocks);
    }

    public static Vector3d openCenter(Vector3d target, @Nullable Vector3d caster, World world, boolean breaksBlocks) {
        var cell = Vector3dUtil.toVector3i(target);
        if (!stopsRays(BlockAccess.blockId(world, cell), breaksBlocks)) {
            return target;
        }
        var nearest = caster != null ? caster : EffectsUtils.blockCenter(new Vector3i(cell).add(Vector3iUtil.UP));
        return Arrays.stream(Vector3iUtil.BLOCK_SIDES)
                .map(side -> new Vector3i(cell).add(side))
                .filter(neighbor -> !stopsRays(BlockAccess.blockId(world, neighbor), false))
                .map(EffectsUtils::blockCenter)
                .min(Comparator.comparingDouble(nearest::distanceSquared))
                .orElse(target);
    }

    private static boolean stopsRays(int blockId, boolean breaksBlocks) {
        if (blockId == BlockType.EMPTY_ID || blockId == BlockType.UNKNOWN_ID) {
            return false;
        }
        if (breaksBlocks) {
            return true;
        }
        var blockType = BlockType.getAssetMap().getAsset(blockId);
        if (blockType == null) {
            return false;
        }
        var gathering = blockType.getGathering();
        return blockType.getExplosionReactionState() != null || gathering == null || !gathering.isSoft();
    }
}
