package com.riprod.hexcode.utils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import org.joml.Vector3d;
import org.joml.Vector3i;

import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.block.BlockSphereUtil;
import com.hypixel.hytale.math.shape.Box;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.math.vector.Vector3dUtil;
import com.hypixel.hytale.math.vector.Vector3iUtil;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.asset.type.blockhitbox.BlockBoundingBoxes;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.Rotation;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import com.hypixel.hytale.server.core.blocktype.component.BlockPhysics;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.entity.InteractionManager;
import com.hypixel.hytale.server.core.event.events.ecs.DamageBlockEvent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.block.BlockEntity;
import com.hypixel.hytale.server.core.modules.blockhealth.BlockHealth;
import com.hypixel.hytale.server.core.modules.blockhealth.BlockHealthSection;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.item.ItemComponent;
import com.hypixel.hytale.server.core.modules.entity.teleport.Teleport;
import com.hypixel.hytale.server.core.modules.interaction.BlockHarvestUtils;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.RootInteraction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.client.ChangeStateInteraction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.data.SingleCollector;
import com.hypixel.hytale.server.core.modules.time.TimeResource;
import com.hypixel.hytale.server.core.prefab.selection.standard.BlockSelection;
import com.hypixel.hytale.server.core.universe.world.SetBlockSettings;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.accessor.SectionReader;
import com.hypixel.hytale.server.core.universe.world.chunk.BlockOperations;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockComponentSection;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockSection;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.FillerBlockUtil;
import com.riprod.hexcode.api.event.BlockMoveEvent;
import com.riprod.hexcode.core.common.glyphs.variables.BlockVar;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.variables.EntityVar;
import com.riprod.hexcode.core.common.glyphs.variables.HexVar;
import com.riprod.hexcode.core.common.protection.BlockAction;
import com.riprod.hexcode.core.common.protection.HexProtection;

public class BlockUtils {

    public static Box resolveBlockDisplayBox(World world, Vector3i blockPos) {
        BlockSection blockSection = BlockAccess.section(world, blockPos);
        if (blockSection == null) {
            return null;
        }

        var rotation = blockSection.getRotationIndex(blockPos.x, blockPos.y, blockPos.z);

        BlockType blockType = BlockType.getAssetMap()
                .getAsset(blockSection.get(blockPos.x, blockPos.y, blockPos.z));
        if (blockType == null)
            return null;
        var hitbox = BlockBoundingBoxes.getAssetMap().getAsset(blockType.getHitboxTypeIndex());
        if (hitbox == null)
            return null;
        return hitbox.get(rotation).getBoundingBox().clone();
    }

    private record BlockMove(Vector3i base, Vector3i dest,
            BlockType blockType, int rotationIndex) {
    }

    private static BlockMove planMove(World world, Vector3i source, Vector3d destination) {

        int blockId = BlockAccess.blockId(world, source);
        if (blockId == BlockType.EMPTY_ID)
            return null;
        BlockType blockType = BlockType.getAssetMap().getAsset(blockId);
        if (blockType == null)
            return null;

        BlockSection sourceSection = BlockAccess.section(world, source);
        if (sourceSection == null)
            return null;

        int filler = sourceSection.getFiller(source.x(), source.y(), source.z());
        source.set(
                source.x() - FillerBlockUtil.unpackX(filler),
                source.y() - FillerBlockUtil.unpackY(filler),
                source.z() - FillerBlockUtil.unpackZ(filler));

        BlockSection baseSection = BlockAccess.section(world, source);
        if (baseSection == null || baseSection.get(source.x, source.y, source.z) != blockId)
            return null;
        int rotationIndex = baseSection.getRotationIndex(source.x, source.y, source.z);

        var dest = Vector3dUtil.toVector3i(destination);
        var destSection = BlockAccess.section(world, dest);
        if (destSection == null || !BlockOperations.testPlaceBlock(world.getChunkStore().getStore(), destSection,
                dest.x, dest.y, dest.z, blockType, rotationIndex))
            return null;

        return new BlockMove(source, dest,
                blockType, rotationIndex);
    }

    private static boolean applyMove(World world, BlockMove move) {
        ChunkStore chunkStore = world.getChunkStore();
        Store<ChunkStore> store = chunkStore.getStore();

        Ref<ChunkStore> srcRef = chunkStore.getChunkSectionReferenceAtBlock(move.base().x(), move.base().y(),
                move.base().z());
        Ref<ChunkStore> dstRef = chunkStore.getChunkSectionReferenceAtBlock(move.dest.x(), move.dest.y(),
                move.dest.z());
        if (srcRef == null || !srcRef.isValid() || dstRef == null || !dstRef.isValid())
            return false;

        BlockComponentSection srcComponents = store.getComponent(srcRef, BlockComponentSection.getComponentType());
        BlockComponentSection dstComponents = store.getComponent(dstRef, BlockComponentSection.getComponentType());

        Holder<ChunkStore> holder = srcComponents == null ? null
                : BlockEntity.takeBlockEntity(store, srcComponents, move.base().x, move.base().y(), move.base().z());

        boolean cleared = BlockOperations.setBlock(chunkStore, srcRef,
                move.base.x(), move.base.y(), move.base.z(),
                BlockType.EMPTY_ID, BlockType.EMPTY,
                RotationTuple.NONE_INDEX, FillerBlockUtil.NO_FILLER,
                SetBlockSettings.NO_SEND_PARTICLES | SetBlockSettings.NO_UPDATE_STATE);

        if (!cleared) {
            if (holder != null && srcComponents != null) {
                BlockEntity.setBlockEntity(store, srcRef, srcComponents,
                        move.base.x(), move.base.y(), move.base.z(),
                        move.blockType(), move.rotationIndex(), holder);
            }
            return false;
        }

        BlockOperations.setBlock(chunkStore, dstRef,
                move.dest.x(), move.dest.y(), move.dest.z(),
                BlockType.getAssetMap().getIndex(move.blockType().getId()), move.blockType(),
                move.rotationIndex(), FillerBlockUtil.NO_FILLER,
                SetBlockSettings.NO_SEND_PARTICLES | SetBlockSettings.NO_UPDATE_STATE
                        | SetBlockSettings.PERFORM_BLOCK_UPDATE);

        if (holder != null && dstComponents != null) {
            BlockEntity.setBlockEntity(store, dstRef, dstComponents,
                    move.dest.x(), move.dest.y(), move.dest.z(),
                    move.blockType(), move.rotationIndex(), holder);
        }

        markDecoAt(world, move.dest);
        return true;
    }

    public static boolean rotateBlock(Vector3i target, Rotation3f rotation, HexContext hexContext, Glyph glyph) {
        var accessor = hexContext.getAccessor();
        var world = accessor.getExternalData().getWorld();
        var caster = hexContext.getRootRef();

        int blockId = BlockAccess.blockId(world, target);
        if (blockId == BlockType.EMPTY_ID)
            return false;
        BlockType blockType = BlockType.getAssetMap().getAsset(blockId);
        if (blockType == null)
            return false;

        BlockSection hitSection = BlockAccess.section(world, target);
        if (hitSection == null)
            return false;

        int filler = hitSection.getFiller(target.x(), target.y(), target.z());
        var base = new Vector3i(
                target.x() - FillerBlockUtil.unpackX(filler),
                target.y() - FillerBlockUtil.unpackY(filler),
                target.z() - FillerBlockUtil.unpackZ(filler));

        var baseSection = BlockAccess.section(world, base);
        if (baseSection == null || baseSection.get(base.x, base.y, base.z) != blockId)
            return false;

        var chunkStore = world.getChunkStore();
        var store = chunkStore.getStore();
        var baseRef = chunkStore.getChunkSectionReferenceAtBlock(base.x, base.y, base.z);
        if (baseRef == null || !baseRef.isValid())
            return false;

        int oldRotation = baseSection.getRotationIndex(base.x, base.y, base.z);
        RotationTuple newRotation = RotationTuple.of(
                Rotation.closestOfDegrees((float) Math.toDegrees(rotation.yaw())),
                Rotation.closestOfDegrees((float) Math.toDegrees(rotation.pitch())),
                Rotation.closestOfDegrees((float) Math.toDegrees(rotation.roll())));
        if (newRotation.index() == oldRotation)
            return true;

        boolean fits = BlockOperations.testPlaceBlock(store, baseSection, base.x, base.y, base.z, blockType,
                newRotation.index(),
                (cx, cy, cz, cellType, cellRotation, cellFiller) -> cx - FillerBlockUtil.unpackX(cellFiller) == base.x
                        && cy - FillerBlockUtil.unpackY(cellFiller) == base.y
                        && cz - FillerBlockUtil.unpackZ(cellFiller) == base.z);
        if (!fits) {
            EffectsUtils.fizzle(glyph, hexContext, new BlockVar(base), "This block does not fit that way");
            return false;
        }

        if (!HexProtection.canModifyBlock(world, caster, accessor, base, BlockAction.BREAK)
                || !HexProtection.canModifyBlock(world, caster, accessor, base, BlockAction.PLACE)) {
            EffectsUtils.fizzle(glyph, hexContext, new BlockVar(base), "This block is protected");
            return false;
        }

        return replaceRotated(world, baseRef, base, blockType, oldRotation, newRotation.index());
    }

    private static boolean replaceRotated(World world, Ref<ChunkStore> baseRef, Vector3i base, BlockType blockType,
            int oldRotation, int newRotation) {
        var chunkStore = world.getChunkStore();
        var store = chunkStore.getStore();
        var baseComponents = store.getComponent(baseRef, BlockComponentSection.getComponentType());

        var holder = baseComponents == null ? null
                : BlockEntity.takeBlockEntity(store, baseComponents, base.x, base.y, base.z);

        var cleared = BlockOperations.setBlock(chunkStore, baseRef, base.x, base.y, base.z,
                BlockType.EMPTY_ID, BlockType.EMPTY,
                RotationTuple.NONE_INDEX, FillerBlockUtil.NO_FILLER,
                SetBlockSettings.NO_SEND_PARTICLES | SetBlockSettings.NO_UPDATE_STATE);

        if (!cleared) {
            if (holder != null && baseComponents != null) {
                BlockEntity.setBlockEntity(store, baseRef, baseComponents, base.x, base.y, base.z,
                        blockType, oldRotation, holder);
            }
            return false;
        }

        BlockOperations.setBlock(chunkStore, baseRef, base.x, base.y, base.z,
                BlockType.getAssetMap().getIndex(blockType.getId()), blockType,
                newRotation, FillerBlockUtil.NO_FILLER,
                SetBlockSettings.NO_SEND_PARTICLES | SetBlockSettings.NO_UPDATE_STATE
                        | SetBlockSettings.PERFORM_BLOCK_UPDATE);

        if (holder != null && baseComponents != null) {
            BlockEntity.setBlockEntity(store, baseRef, baseComponents, base.x, base.y, base.z,
                    blockType, newRotation, holder);
        }
        markDecoAt(world, base);
        return true;
    }

    private static void markDecoAt(World world, Vector3i pos) {
        Ref<ChunkStore> sectionRef = world.getChunkStore().getChunkSectionReferenceAtBlock(pos.x, pos.y, pos.z);
        if (sectionRef == null || !sectionRef.isValid())
            return;
        BlockPhysics.markDeco(world.getChunkStore().getStore(), sectionRef, pos.x, pos.y, pos.z);
    }

    private static boolean isMultiCell(World world, Vector3i pos) {
        BlockSection section = BlockAccess.section(world, pos);
        if (section == null)
            return false;
        return FillerBlockUtil.multiCellFootprint(section.get(pos.x, pos.y, pos.z),
                section.getRotationIndex(pos.x, pos.y, pos.z)) != null;
    }

    public static boolean canMove(Vector3i block, ComponentAccessor<EntityStore> accessor) {
        var event = new BlockMoveEvent(block);
        accessor.invoke(event);
        return !event.isCancelled();
    }

    public static boolean useLeavesCurrentState(BlockType blockType) {
        var state = blockType.getCurrentInteractionState();
        var interactionId = blockType.getInteractions().get(InteractionType.Use);
        var root = interactionId != null ? RootInteraction.getAssetMap().getAsset(interactionId) : null;
        if (state == null || root == null) {
            return false;
        }
        var collector = new SingleCollector<Boolean>((tag, context, interaction) -> {
            if (!(interaction instanceof ChangeStateInteraction)
                    || !(interaction.toPacket() instanceof com.hypixel.hytale.protocol.ChangeStateInteraction packet)
                    || packet.stateChanges == null) {
                return null;
            }
            var next = packet.stateChanges.get(state);
            return next != null && !next.equals(state) ? Boolean.TRUE : null;
        });
        InteractionManager.walkChain(collector, InteractionType.Use, InteractionContext.withoutEntity(), root);
        return collector.getResult() != null;
    }

    public static boolean moveToDestination(HexVar var, Vector3d dest, World world, HexContext hexContext,
            Glyph glyph) {
        CommandBuffer<EntityStore> accessor = hexContext.getAccessor();
        Ref<EntityStore> caster = hexContext.getRootRef();
        var block = HexVarUtil.blockPosition(var, accessor);
        if (block == null) {
            EffectsUtils.fizzle(glyph, hexContext, var, "This cannot be moved");
            return false;
        }
        if (var instanceof EntityVar entityVar) {
            var entityRef = entityVar.getRef(accessor);
            if (!HexProtection.canAffectEntity(world, caster, accessor, entityRef)) {
                EffectsUtils.fizzle(glyph, hexContext, entityVar, "This target is protected");
                return false;
            }

            if (accessor.getComponent(entityRef, TransformComponent.getComponentType()) == null)
                return false;

            accessor.putComponent(entityRef, Teleport.getComponentType(),
                    new Teleport(dest, Rotation3f.NaN));
            return true;
        }
        return moveBlockGated(block, dest, world, hexContext, glyph);
    }

    private static boolean moveBlockGated(Vector3i source, Vector3d dest, World world,
            HexContext hexContext, Glyph glyph) {
        var accessor = hexContext.getAccessor();
        var caster = hexContext.getRootRef();
        if (!canMove(source, accessor)) {
            EffectsUtils.fizzle(glyph, hexContext, new BlockVar(source), "This cannot be moved");
            return false;
        }
        BlockMove move = planMove(world, source, dest);
        if (move == null) {
            EffectsUtils.fizzle(glyph, hexContext, new BlockVar(source), "This block cannot be moved there");
            return false;
        }

        if (!HexProtection.canModifyBlock(world, caster, accessor, move.base(), BlockAction.BREAK)
                || !HexProtection.canModifyBlock(world, caster, accessor, move.dest(), BlockAction.PLACE)) {
            EffectsUtils.fizzle(glyph, hexContext, new BlockVar(move.base()), "This block is protected");
            return false;
        }
        if (!applyMove(world, move)) {
            EffectsUtils.fizzle(glyph, hexContext, new BlockVar(source), "This block cannot be moved there");
            return false;
        }
        return true;
    }

    public static boolean swapPair(HexVar a, HexVar b, World world, HexContext hexContext, Glyph glyph) {
        CommandBuffer<EntityStore> accessor = hexContext.getAccessor();
        Ref<EntityStore> caster = hexContext.getRootRef();
        var blockA = HexVarUtil.blockPosition(a, accessor);
        var blockB = HexVarUtil.blockPosition(b, accessor);
        if (blockA == null || blockB == null) {
            EffectsUtils.fizzle(glyph, hexContext, blockA == null ? a : b, "This cannot be moved");
            return false;
        }

        var stuckA = !(a instanceof EntityVar) && !canMove(blockA, accessor);
        if (stuckA || !(b instanceof EntityVar) && !canMove(blockB, accessor)) {
            EffectsUtils.fizzle(glyph, hexContext, stuckA ? a : b, "This cannot be moved");
            return false;
        }

        if (a instanceof EntityVar || b instanceof EntityVar) {
            var posA = a.position(accessor);
            var posB = b.position(accessor);
            var movedA = moveToDestination(a, posB, world, hexContext, glyph);
            var movedB = moveToDestination(b, posA, world, hexContext, glyph);
            return movedA || movedB;
        }

        if (!HexProtection.canModifyBlock(world, caster, accessor, blockA, BlockAction.BREAK)
                || !HexProtection.canModifyBlock(world, caster, accessor, blockB,
                        BlockAction.BREAK)) {
            EffectsUtils.fizzle(glyph, hexContext, a, "This block is protected");
            return false;
        }

        var reader = new SectionReader(world.getChunkStore());
        var cursorA = reader.sectionCursor();
        var cursorB = reader.sectionCursor();
        if (!cursorA.moveTo(blockA.x, blockA.y, blockA.z) || !cursorB.moveTo(blockB.x, blockB.y, blockB.z)) {
            EffectsUtils.fizzle(glyph, hexContext, a, "One of these blocks is not loaded");
            return false;
        }

        if (isMultiCell(world, blockA) || isMultiCell(world, blockB)) {
            EffectsUtils.fizzle(glyph, hexContext, a, "Large blocks cannot be swapped");
            return false;
        }

        var selA = new BlockSelection();
        selA.setPosition(blockA.x, blockA.y, blockA.z);
        cursorA.copyInto(selA);

        var selB = new BlockSelection();
        selB.setPosition(blockB.x, blockB.y, blockB.z);
        cursorB.copyInto(selB);

        selA.setPosition(blockB.x, blockB.y, blockB.z);
        selB.setPosition(blockA.x, blockA.y, blockA.z);
        selA.placeNoReturn(world, new Vector3i(), accessor);
        selB.placeNoReturn(world, new Vector3i(), accessor);
        return true;
    }

    public static List<Vector3i> sphere(Vector3i center, float radius) {
        var cells = new ArrayList<Vector3i>();
        if (radius <= 0f) {
            cells.add(new Vector3i(center));
            return cells;
        }
        BlockSphereUtil.forEachBlockExact(center.x, center.y, center.z, radius, cells, (x, y, z, out) -> {
            if (center.distanceSquared(x, y, z) <= radius * radius) {
                out.add(new Vector3i(x, y, z));
            }
            return true;
        });
        return cells;
    }

    public static Set<Vector3i> blocksInSphere(World world, Vector3i center, float radius) {
        var blocks = new LinkedHashSet<Vector3i>();
        for (var cell : sphere(center, radius)) {
            if (BlockAccess.blockId(world, cell) != BlockType.EMPTY_ID) {
                blocks.add(BlockAccess.resolveBase(world, cell));
            }
        }
        return blocks;
    }

    public static boolean isBreakable(@Nullable BlockType blockType) {
        var gathering = blockType != null ? blockType.getGathering() : null;
        return gathering != null && (gathering.getBreaking() != null || gathering.isSoft());
    }

    public static boolean blockToEntity(BlockAccess.Cursor cursor, @Nullable Ref<EntityStore> owner,
            ComponentAccessor<EntityStore> accessor) {
        var blockType = cursor.blockType();
        var item = isBreakable(blockType) ? blockType.getItem() : null;
        if (item == null) {
            return false;
        }
        var blockId = cursor.blockId();
        var instigator = HexRefs.live(owner, accessor);
        BlockHarvestUtils.performBlockBreak(new Vector3i(cursor.get()), blockType, null, 0, null, null,
                SetBlockSettings.NONE, instigator, instigator, cursor.sectionRef(), accessor, cursor.chunkStore().getStore());
        if (cursor.blockId() == blockId) {
            return false;
        }

        var holder = ItemComponent.generateItemDrop(accessor, new ItemStack(item.getId(), 1),
                Vector3iUtil.toVector3d(cursor.get()).add(0.5, 0, 0.5), new Rotation3f(), 0, 0, 0);
        if (holder == null) {
            return false;
        }
        accessor.addEntity(holder, AddReason.SPAWN);
        return true;
    }

    public static boolean damageBlock(BlockAccess.Cursor cursor, @Nullable Ref<EntityStore> owner,
            ComponentAccessor<EntityStore> accessor, float damage) {
        var blockType = cursor.blockType();
        if (!isBreakable(blockType)) {
            return false;
        }
        var chunkStore = cursor.chunkStore().getStore();
        var position = cursor.get();
        var blockHealthSection = chunkStore.getComponent(cursor.sectionRef(), BlockHealthSection.getComponentType());
        var health = blockHealthSection.getHealth(position.x, position.y, position.z);

        var event = new DamageBlockEvent(cursor.chunkStore(), null, position, blockType, health, damage);
        var instigator = HexRefs.live(owner, accessor);
        if (instigator != null) {
            accessor.invoke(instigator, event);
        } else {
            accessor.invoke(event);
        }
        if (event.isCancelled()) {
            return false;
        }

        var remainingHealth = blockHealthSection.damage(position.x, position.y, position.z, event.getDamage(),
                accessor.getResource(TimeResource.getResourceType()).getNow());
        if (BlockHealth.isDestroyed(remainingHealth)) {
            destroy(cursor, blockType, instigator, accessor);
        }
        return true;
    }

    private static void destroy(BlockAccess.Cursor cursor, BlockType blockType, @Nullable Ref<EntityStore> instigator,
            ComponentAccessor<EntityStore> accessor) {
        var breaking = blockType.getGathering().getBreaking();
        var soft = blockType.getGathering().getSoft();
        BlockHarvestUtils.performBlockBreak(cursor.get(), blockType, null,
                breaking != null ? breaking.getQuantity() : 1,
                breaking != null ? breaking.getItemId() : soft.getItemId(),
                breaking != null ? breaking.getDropListId() : soft.getDropListId(),
                SetBlockSettings.NONE, instigator, null, cursor.sectionRef(), accessor, cursor.chunkStore().getStore());
    }
}
