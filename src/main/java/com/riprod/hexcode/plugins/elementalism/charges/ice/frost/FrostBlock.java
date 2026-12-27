package com.riprod.hexcode.plugins.elementalism.charges.ice.frost;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import org.joml.Vector3i;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.math.shape.Box;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import com.hypixel.hytale.server.core.asset.type.fluid.Fluid;
import com.hypixel.hytale.server.core.asset.type.fluid.FluidTicker;
import com.hypixel.hytale.server.core.modules.entity.component.BoundingBox;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.selector.Selector;
import com.hypixel.hytale.server.core.universe.world.SetBlockSettings;
import com.hypixel.hytale.server.core.universe.world.chunk.section.FluidSection;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.protection.BlockAction;
import com.riprod.hexcode.core.common.protection.HexProtection;
import com.riprod.hexcode.plugins.elementalism.charges.StageBlock;
import com.riprod.hexcode.plugins.elementalism.components.assets.StatusAsset;
import com.riprod.hexcode.plugins.elementalism.components.blocks.BlockStatusSection;
import com.riprod.hexcode.plugins.elementalism.utils.StatusUtils;
import com.riprod.hexcode.plugins.hexCore.glyphs.effects.growth.utils.GrowthUtils;
import com.riprod.hexcode.plugins.hexCore.glyphs.effects.growth.utils.GrowthUtils.Outcome;
import com.riprod.hexcode.utils.BlockAccess;
import com.riprod.hexcode.utils.BlockUtils;

public class FrostBlock extends StageBlock {
    public static final String TYPE = "Frost";
    public static final BuilderCodec<FrostBlock> CODEC;
    private static final double ENTITY_REACH = 4.0;
    private static final double CONTACT = 0.01;

    private String[] snow = {};
    private float radius = 0f;
    @Nullable
    private String ice;
    private Set<String> fluids = Set.of();
    private float duration = 20f;
    @Nullable
    private String status;

    @Override
    public boolean apply(Vector3i block, HexContext ctx, CommandBuffer<EntityStore> buffer, Runnable settled) {
        var cursor = new BlockAccess.Cursor(buffer.getExternalData().getWorld());
        var living = livingAround(block, buffer);
        var changed = coverInSnow(cursor, block, living, ctx, buffer);
        var iceType = this.ice != null ? BlockType.getAssetMap().getAsset(this.ice) : null;
        if (iceType != null) {
            for (var cell : BlockUtils.sphere(block, this.radius)) {
                changed |= freeze(cursor, cell, iceType, living, ctx, buffer);
            }
        }
        if (changed) {
            settled.run();
        }
        return changed;
    }

    private boolean coverInSnow(BlockAccess.Cursor cursor, Vector3i block, List<Box> living, HexContext ctx,
            CommandBuffer<EntityStore> buffer) {
        var ground = cursor.blockType(block);
        var above = new Vector3i(block).add(0, 1, 0);
        return ground != null && FluidTicker.isFullySolid(ground) && !isOccupied(above, living)
                && GrowthUtils.plant(cursor, above, this.snow, ctx.getRootRef(), buffer) == Outcome.GREW;
    }

    private boolean freeze(BlockAccess.Cursor cursor, Vector3i cell, BlockType iceType, List<Box> living,
            HexContext ctx, CommandBuffer<EntityStore> buffer) {
        var sectionRef = cursor.sectionRef(cell);
        if (sectionRef == null) {
            return false;
        }
        if (cursor.blockType() == iceType) {
            return StatusUtils.applyBlock(cursor.world(), cell, this.status, this.duration);
        }
        var store = cursor.chunkStore().getStore();
        var fluidSection = store.getComponent(sectionRef, FluidSection.getComponentType());
        var fluid = fluidSection != null
                ? Fluid.getAssetMap().getAsset(fluidSection.getFluidId(cell.x, cell.y, cell.z))
                : null;
        if (cursor.blockId() != BlockType.EMPTY_ID || fluid == null || !this.fluids.contains(fluid.getId())
                || isOccupied(cell, living) || !HexProtection.canModifyBlock(cursor.world(), ctx.getRootRef(),
                        buffer, new Vector3i(cell), BlockAction.PLACE)) {
            return false;
        }
        var level = fluidSection.getFluidLevel(cell.x, cell.y, cell.z);
        if (!BlockAccess.setBlock(cursor, cell, iceType, RotationTuple.NONE_INDEX,
                SetBlockSettings.PERFORM_BLOCK_UPDATE)) {
            return false;
        }
        if (!StatusUtils.applyBlock(cursor.world(), cell, this.status, this.duration)) {
            BlockAccess.clearBlock(cursor.world(), cell, SetBlockSettings.PERFORM_BLOCK_UPDATE);
            return false;
        }
        fluidSection.setFluid(cell.x, cell.y, cell.z, Fluid.EMPTY_ID, (byte) 0);
        store.getComponent(sectionRef, BlockStatusSection.getComponentType())
                .get(ChunkUtil.indexBlock(cell.x, cell.y, cell.z)).getLast().thawInto(fluid.getId(), level);
        return true;
    }

    private List<Box> livingAround(Vector3i block, CommandBuffer<EntityStore> buffer) {
        var boxes = new ArrayList<Box>();
        Selector.selectNearbyEntities(buffer, EffectsUtils.blockCenter(block), this.radius + ENTITY_REACH, ref -> {
            var transform = buffer.getComponent(ref, TransformComponent.getComponentType());
            var bounds = buffer.getComponent(ref, BoundingBox.getComponentType());
            if (transform != null && bounds != null) {
                boxes.add(new Box(bounds.getBoundingBox()).offset(transform.getPosition()));
            }
        }, ref -> buffer.getComponent(ref, EntityStatMap.getComponentType()) != null);
        return boxes;
    }

    private static boolean isOccupied(Vector3i cell, List<Box> living) {
        var inside = new Box(cell.x + CONTACT, cell.y + CONTACT, cell.z + CONTACT,
                cell.x + 1 - CONTACT, cell.y + 1 - CONTACT, cell.z + 1 - CONTACT);
        return living.stream().anyMatch(inside::isIntersecting);
    }

    static {
        CODEC = BuilderCodec.builder(FrostBlock.class, FrostBlock::new)
                .append(new KeyedCodec<>("Snow", Codec.STRING_ARRAY),
                        (b, v) -> b.snow = v, b -> b.snow)
                .addValidator(Validators.nonNull())
                .addValidatorLate(() -> BlockType.VALIDATOR_CACHE.getArrayValidator().late())
                .documentation("Blocks of which one is placed on top of the target, when it is a full solid block. Empty places none")
                .add()
                .<Float>append(new KeyedCodec<>("Radius", Codec.FLOAT),
                        (b, v) -> b.radius = v, b -> b.radius)
                .addValidator(Validators.min(0.0f))
                .documentation("Radius in blocks in which Fluids freeze. 0 freezes only the target cell")
                .add()
                .append(new KeyedCodec<>("Ice", Codec.STRING),
                        (b, v) -> b.ice = v, b -> b.ice)
                .addValidatorLate(() -> BlockType.VALIDATOR_CACHE.getValidator().late())
                .documentation("Block that frozen fluid becomes until it thaws or breaks. Absent freezes nothing")
                .add()
                .append(new KeyedCodec<>("Fluids", Codec.STRING_ARRAY),
                        (b, v) -> b.fluids = Set.of(v), b -> b.fluids.toArray(String[]::new))
                .addValidator(Validators.nonNull())
                .addValidatorLate(() -> Fluid.VALIDATOR_CACHE.getArrayValidator().late())
                .documentation("Fluids that freeze")
                .add()
                .<Float>append(new KeyedCodec<>("Duration", Codec.FLOAT),
                        (b, v) -> b.duration = v, b -> b.duration)
                .addValidator(Validators.greaterThan(0.0f))
                .documentation("Seconds until the ice thaws. Freezing it again adds to the time left")
                .add()
                .append(new KeyedCodec<>("Status", Codec.STRING),
                        (b, v) -> b.status = v, b -> b.status)
                .addValidator(StatusAsset.VALIDATOR_CACHE.getValidator())
                .documentation("Block status the ice holds until it thaws, required with Ice. Removing the status thaws the ice")
                .add()
                .afterDecode((b, extraInfo) -> {
                    if (b.ice != null && b.status == null) {
                        extraInfo.getValidationResults().fail("Status is required with Ice");
                    }
                })
                .build();
    }
}
