package com.riprod.hexcode.plugins.elementalism.charges.fire.light;

import javax.annotation.Nullable;

import org.joml.Vector3i;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.asset.type.fluid.FireFluidTicker;
import com.hypixel.hytale.server.core.asset.type.fluid.Fluid;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockSection;
import com.hypixel.hytale.server.core.universe.world.chunk.section.FluidSection;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.protection.BlockAction;
import com.riprod.hexcode.core.common.protection.HexProtection;
import com.riprod.hexcode.plugins.elementalism.charges.StageBlock;
import com.riprod.hexcode.utils.BlockAccess;
import com.riprod.hexcode.utils.BlockUtils;
import com.riprod.hexcode.utils.UseInteractionUtils;

public class LightBlock extends StageBlock {
    public static final String TYPE = "Light";
    public static final BuilderCodec<LightBlock> CODEC;

    private String fluid;
    private byte fluidLevel = 1;
    private String unlitState;
    private boolean catchStuffOnFire = false;

    @Override
    public boolean apply(Vector3i block, HexContext ctx, CommandBuffer<EntityStore> buffer, Runnable settled) {
        var world = buffer.getExternalData().getWorld();
        var caster = ctx.getRootRef();
        var blockType = BlockAccess.blockType(world, block);
        if (blockType == null) {
            return false;
        }
        if (this.unlitState.equals(blockType.getCurrentInteractionState())
                && BlockUtils.useLeavesCurrentState(blockType)) {
            return UseInteractionUtils.useBlock(buffer, caster, world, block,
                    settled) == UseInteractionUtils.Outcome.STARTED;
        }
        var fire = this.catchStuffOnFire ? flammableFire(blockType) : null;
        if (fire == null
                || !HexProtection.canModifyBlock(world, caster, buffer, new Vector3i(block), BlockAction.PLACE)
                || !placeFire(world, block, fire)) {
            return false;
        }
        settled.run();
        return true;
    }

    @Nullable
    private Fluid flammableFire(BlockType blockType) {
        var fire = Fluid.getAssetMap().getAsset(this.fluid);
        var data = blockType.getData();
        if (fire == null || data == null || !(fire.getTicker() instanceof FireFluidTicker ticker)) {
            return null;
        }
        for (var flammability : ticker.getSortedFlammabilityConfigs()) {
            var pattern = flammability.getTagPattern();
            if (pattern != null && pattern.test(data.getTags())) {
                return fire;
            }
        }
        return null;
    }

    private boolean placeFire(World world, Vector3i position, Fluid fire) {
        var sectionRef = BlockAccess.sectionRef(world, position);
        if (sectionRef == null) {
            return false;
        }
        var store = world.getChunkStore().getStore();
        var fluids = store.getComponent(sectionRef, FluidSection.getComponentType());
        var blocks = store.getComponent(sectionRef, BlockSection.getComponentType());
        if (fluids == null || blocks == null
                || fluids.getFluidId(position.x, position.y, position.z) != Fluid.EMPTY_ID) {
            return false;
        }
        fluids.setFluid(position.x, position.y, position.z, fire, this.fluidLevel);
        blocks.setTicking(position.x, position.y, position.z, true);
        return true;
    }

    static {
        CODEC = BuilderCodec.builder(LightBlock.class, LightBlock::new)
                .append(new KeyedCodec<>("Fluid", Codec.STRING),
                        (b, v) -> b.fluid = v, b -> b.fluid)
                .addValidator(Validators.nonNull())
                .addValidator(Fluid.VALIDATOR_CACHE.getValidator())
                .documentation("Fire fluid placed on a flammable block. Its fire ticker decides which blocks are flammable")
                .add()
                .<Byte>append(new KeyedCodec<>("FluidLevel", Codec.BYTE),
                        (b, v) -> b.fluidLevel = v, b -> b.fluidLevel)
                .addValidator(Validators.range((byte) 1, (byte) 15))
                .documentation("Fluid level the fire is placed at")
                .add()
                .append(new KeyedCodec<>("UnlitState", Codec.STRING),
                        (b, v) -> b.unlitState = v, b -> b.unlitState)
                .addValidator(Validators.nonNull())
                .addValidator(Validators.nonEmptyString())
                .documentation("Block state of an unlit candle, torch or lantern. A block in this state runs its Use interaction to light")
                .add()
                .append(new KeyedCodec<>("CatchStuffOnFire", Codec.BOOLEAN),
                        (b, v) -> b.catchStuffOnFire = v, b -> b.catchStuffOnFire)
                .documentation("Whether a flammable block catches fire")
                .add()
                .build();
    }
}
