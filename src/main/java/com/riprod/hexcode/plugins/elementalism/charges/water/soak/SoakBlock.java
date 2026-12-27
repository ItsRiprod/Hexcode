package com.riprod.hexcode.plugins.elementalism.charges.water.soak;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.joml.Vector3i;

import com.hypixel.hytale.builtin.adventure.farming.states.TilledSoilBlock;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.server.core.asset.type.fluid.FireFluidTicker;
import com.hypixel.hytale.server.core.asset.type.fluid.Fluid;
import com.hypixel.hytale.server.core.modules.block.BlockEntity;
import com.hypixel.hytale.server.core.modules.time.WorldTimeResource;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockComponentSection;
import com.hypixel.hytale.server.core.universe.world.chunk.section.FluidSection;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.FillerBlockUtil;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.protection.BlockAction;
import com.riprod.hexcode.core.common.protection.HexProtection;
import com.riprod.hexcode.plugins.elementalism.charges.StageBlock;
import com.riprod.hexcode.utils.BlockAccess;
import com.riprod.hexcode.utils.BlockUtils;

public class SoakBlock extends StageBlock {
    public static final String TYPE = "Soak";
    public static final BuilderCodec<SoakBlock> CODEC;

    private float radius = 2f;
    private long hydrateDuration = 300;

    @Override
    public boolean apply(Vector3i block, HexContext ctx, CommandBuffer<EntityStore> buffer, Runnable settled) {
        var caster = ctx.getRootRef();
        var cursor = new BlockAccess.Cursor(buffer.getExternalData().getWorld());
        var wateredUntil = buffer.getResource(WorldTimeResource.getResourceType()).getGameTime()
                .plus(this.hydrateDuration, ChronoUnit.SECONDS);
        var changed = cursor.blockType(block) != null
                && HexProtection.canModifyBlock(cursor.world(), caster, buffer, new Vector3i(block), BlockAction.PLACE);
        for (var cell : BlockUtils.sphere(block, this.radius)) {
            changed |= extinguish(cursor, cell, caster, buffer);
            changed |= hydrate(cursor, cell, wateredUntil, caster, buffer);
        }
        if (changed) {
            settled.run();
        }
        return changed;
    }

    private static boolean extinguish(BlockAccess.Cursor cursor, Vector3i pos, Ref<EntityStore> caster,
            CommandBuffer<EntityStore> buffer) {
        var sectionRef = cursor.sectionRef(pos);
        if (sectionRef == null) {
            return false;
        }
        var fluids = cursor.chunkStore().getStore().getComponent(sectionRef, FluidSection.getComponentType());
        if (fluids == null) {
            return false;
        }
        var fluid = Fluid.getAssetMap().getAsset(fluids.getFluidId(pos.x, pos.y, pos.z));
        if (fluid == null || !(fluid.getTicker() instanceof FireFluidTicker)
                || !HexProtection.canModifyBlock(cursor.world(), caster, buffer, new Vector3i(pos), BlockAction.BREAK)) {
            return false;
        }
        return fluids.setFluid(pos.x, pos.y, pos.z, Fluid.EMPTY_ID, (byte) 0);
    }

    private static boolean hydrate(BlockAccess.Cursor cursor, Vector3i pos, Instant wateredUntil,
            Ref<EntityStore> caster, CommandBuffer<EntityStore> buffer) {
        var blockType = cursor.blockType(pos);
        var section = cursor.section(pos);
        var sectionRef = cursor.sectionRef();
        if (blockType == null || section == null || sectionRef == null) {
            return false;
        }
        var index = ChunkUtil.indexBlock(pos.x, pos.y, pos.z);
        if (section.getFiller(index) != FillerBlockUtil.NO_FILLER
                || !BlockEntity.declaresComponent(blockType, TilledSoilBlock.getComponentType())
                || !HexProtection.canModifyBlock(cursor.world(), caster, buffer, new Vector3i(pos), BlockAction.PLACE)) {
            return false;
        }
        var store = cursor.chunkStore().getStore();
        var components = store.getComponent(sectionRef, BlockComponentSection.getComponentType());
        if (components == null) {
            return false;
        }
        var blockRef = BlockEntity.ensureBlockEntity(store, sectionRef, components, pos.x, pos.y, pos.z, blockType,
                FillerBlockUtil.NO_FILLER);
        var soil = blockRef != null && blockRef.isValid()
                ? store.getComponent(blockRef, TilledSoilBlock.getComponentType())
                : null;
        if (soil == null) {
            return false;
        }
        soil.setWateredUntil(wateredUntil);
        components.markBlockNeedsSaving(index);
        section.setTicking(pos.x, pos.y, pos.z, true);
        section.scheduleTick(index, wateredUntil);
        var above = new Vector3i(pos.x, pos.y + 1, pos.z);
        var aboveSection = cursor.section(above);
        if (aboveSection != null) {
            aboveSection.setTicking(above.x, above.y, above.z, true);
        }
        return true;
    }

    static {
        CODEC = BuilderCodec.builder(SoakBlock.class, SoakBlock::new)
                .<Float>append(new KeyedCodec<>("Radius", Codec.FLOAT),
                        (b, v) -> b.radius = v, b -> b.radius)
                .addValidator(Validators.greaterThan(0.0f))
                .documentation("Radius in blocks in which fire is put out and farmland is watered")
                .add()
                .<Long>append(new KeyedCodec<>("HydrateDuration", Codec.LONG),
                        (b, v) -> b.hydrateDuration = v, b -> b.hydrateDuration)
                .addValidator(Validators.greaterThan(0L))
                .documentation("Game seconds farmland stays watered, matching the watering can's Duration")
                .add()
                .build();
    }
}
