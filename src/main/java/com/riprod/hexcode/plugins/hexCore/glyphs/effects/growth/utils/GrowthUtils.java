package com.riprod.hexcode.plugins.hexCore.glyphs.effects.growth.utils;

import java.util.concurrent.ThreadLocalRandom;

import javax.annotation.Nullable;

import org.joml.Vector3i;

import com.hypixel.hytale.builtin.adventure.farming.states.FarmingBlock;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import com.hypixel.hytale.server.core.modules.block.BlockEntity;
import com.hypixel.hytale.server.core.modules.time.WorldTimeResource;
import com.hypixel.hytale.server.core.universe.world.SetBlockSettings;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.chunk.BlockOperations;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockComponentSection;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockSection;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.protection.BlockAction;
import com.riprod.hexcode.core.common.protection.HexProtection;
import com.riprod.hexcode.utils.BlockAccess;
import com.riprod.hexcode.utils.LogScopes;

public final class GrowthUtils {
    private static final HytaleLogger LOGGER = HytaleLogger.get(LogScopes.GLYPH);

    public enum Outcome {
        GREW,
        MATURE,
        PROTECTED,
        UNSUITABLE
    }

    private GrowthUtils() {
    }

    public static Outcome advanceCrop(World world, Vector3i pos, int stagesToAdvance,
            @Nullable Ref<EntityStore> caster, CommandBuffer<EntityStore> buffer) {
        var blockType = BlockAccess.blockType(world, pos);
        var sectionRef = BlockAccess.sectionRef(world, pos);
        var farming = blockType != null ? blockType.getFarming() : null;
        if (farming == null || farming.getStages() == null || sectionRef == null) {
            return Outcome.UNSUITABLE;
        }

        var chunkStore = world.getChunkStore().getStore();
        var blocks = chunkStore.getComponent(sectionRef, BlockSection.getComponentType());
        var components = chunkStore.getComponent(sectionRef, BlockComponentSection.getComponentType());
        if (blocks == null || components == null) {
            return Outcome.UNSUITABLE;
        }

        var blockIndex = ChunkUtil.indexBlock(pos.x, pos.y, pos.z);
        var blockRef = components.getBlockReference(blockIndex);
        if ((blockRef == null || !blockRef.isValid())
                && BlockEntity.declaresComponent(blockType, FarmingBlock.getComponentType())) {
            blockRef = BlockEntity.ensureBlockEntity(chunkStore, sectionRef, components,
                    pos.x, pos.y, pos.z, blockType, blocks.getFiller(blockIndex));
        }
        var crop = blockRef != null && blockRef.isValid()
                ? chunkStore.getComponent(blockRef, FarmingBlock.getComponentType())
                : null;
        var stages = crop != null ? farming.getStages().get(crop.getCurrentStageSet()) : null;
        if (stages == null || stages.length == 0) {
            return Outcome.UNSUITABLE;
        }

        var currentStage = Math.min((int) crop.getGrowthProgress(), stages.length - 1);
        var newStage = Math.min(currentStage + stagesToAdvance, stages.length - 1);
        if (newStage <= currentStage) {
            return Outcome.MATURE;
        }
        if (!HexProtection.canModifyBlock(world, caster, buffer, new Vector3i(pos), BlockAction.PLACE)) {
            return Outcome.PROTECTED;
        }

        var now = world.getEntityStore().getStore().getResource(WorldTimeResource.getResourceType()).getGameTime();
        crop.setGrowthProgress(newStage);
        crop.setExecutions(0);
        crop.setGeneration(crop.getGeneration() + 1);
        crop.setLastTickGameTime(now);
        components.markBlockNeedsSaving(blockIndex);

        blocks.scheduleTick(blockIndex, now);
        stages[newStage].apply(chunkStore, sectionRef, blockRef,
                ChunkUtil.localCoordinate(pos.x), ChunkUtil.localCoordinate(pos.y),
                ChunkUtil.localCoordinate(pos.z), currentStage >= 0 ? stages[currentStage] : null);
        blocks.setTicking(pos.x, pos.y, pos.z, true);

        LOGGER.atFine().log("growth: advanced crop at %s from stage %d to %d", pos, currentStage, newStage);
        return Outcome.GREW;
    }

    public static Outcome plant(BlockAccess.Cursor cursor, Vector3i pos, String[] vegetation,
            @Nullable Ref<EntityStore> caster, CommandBuffer<EntityStore> buffer) {
        var section = cursor.section(pos);
        if (section == null || vegetation.length == 0 || cursor.blockId() != BlockType.EMPTY_ID) {
            return Outcome.UNSUITABLE;
        }
        if (!HexProtection.canModifyBlock(cursor.world(), caster, buffer, pos, BlockAction.PLACE)) {
            return Outcome.PROTECTED;
        }
        var plant = BlockType.getAssetMap()
                .getAsset(vegetation[ThreadLocalRandom.current().nextInt(vegetation.length)]);
        if (plant == null || !BlockOperations.testPlaceBlock(cursor.chunkStore().getStore(), cursor.section(pos),
                pos.x, pos.y, pos.z, plant, RotationTuple.NONE_INDEX)) {
            return Outcome.UNSUITABLE;
        }
        return BlockAccess.setBlock(cursor, pos, plant, RotationTuple.NONE_INDEX, SetBlockSettings.PERFORM_BLOCK_UPDATE)
                ? Outcome.GREW
                : Outcome.UNSUITABLE;
    }

    public static boolean isGround(@Nullable BlockType blockType, String[] prefixes) {
        var id = blockType != null ? blockType.getId() : null;
        if (id == null) {
            return false;
        }
        for (var prefix : prefixes) {
            if (id.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
