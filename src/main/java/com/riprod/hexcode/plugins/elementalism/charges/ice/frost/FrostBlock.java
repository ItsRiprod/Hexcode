package com.riprod.hexcode.plugins.elementalism.charges.ice.frost;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3i;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.math.shape.Box;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.asset.type.fluid.FluidTicker;
import com.hypixel.hytale.server.core.modules.entity.component.BoundingBox;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.selector.Selector;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.plugins.elementalism.charges.StageBlock;
import com.riprod.hexcode.plugins.hexCore.glyphs.effects.growth.utils.GrowthUtils;
import com.riprod.hexcode.plugins.hexCore.glyphs.effects.growth.utils.GrowthUtils.Outcome;
import com.riprod.hexcode.utils.BlockAccess;

public class FrostBlock extends StageBlock {
    public static final String TYPE = "Frost";
    public static final BuilderCodec<FrostBlock> CODEC;
    private static final double ENTITY_REACH = 4.0;
    private static final double CONTACT = 0.01;

    private String[] snow = {};

    @Override
    public boolean apply(Vector3i block, HexContext ctx, CommandBuffer<EntityStore> buffer, Runnable settled) {
        var cursor = new BlockAccess.Cursor(buffer.getExternalData().getWorld());
        var changed = coverInSnow(cursor, block, livingAround(block, buffer), ctx, buffer);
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

    private static List<Box> livingAround(Vector3i block, CommandBuffer<EntityStore> buffer) {
        var boxes = new ArrayList<Box>();
        Selector.selectNearbyEntities(buffer, EffectsUtils.blockCenter(block), ENTITY_REACH, ref -> {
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
                .build();
    }
}
