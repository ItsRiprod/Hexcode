package com.riprod.hexcode.plugins.hexCore.glyphs.effects.phase;

import java.util.ArrayList;
import java.util.Arrays;

import javax.annotation.Nullable;

import org.joml.Vector3d;
import org.joml.Vector3i;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockGathering;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import com.hypixel.hytale.server.core.universe.world.SetBlockSettings;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.core.common.construct.system.HexConstructSpawner;
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.execution.impact.Impact;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.variables.BlockVar;
import com.riprod.hexcode.core.common.glyphs.variables.HexVar;
import com.riprod.hexcode.core.common.protection.BlockAction;
import com.riprod.hexcode.core.common.protection.HexProtection;
import com.riprod.hexcode.utils.BlockAccess;
import com.riprod.hexcode.utils.BlockUtils;
import com.riprod.hexcode.utils.HexVarUtil;
import com.riprod.hexcode.utils.LogScopes;

public class PhaseGlyph extends GlyphAsset {

    private static final HytaleLogger LOGGER = HytaleLogger.get(LogScopes.GLYPH);

    public static final String TYPE = "Phase";

    @Nullable
    private Impact crushDamageImpact;
    private String damageCauseId = "Environment";

    public static final BuilderCodec<PhaseGlyph> CODEC = BuilderCodec
            .builder(PhaseGlyph.class, PhaseGlyph::new, GlyphAsset.ABSTRACT_CODEC)
            .append(new KeyedCodec<>("CrushDamageImpact", Impact.CODEC),
                    (c, v) -> c.crushDamageImpact = v, c -> c.crushDamageImpact)
            .add()
            .append(new KeyedCodec<>("DamageCause", DamageCause.CHILD_ASSET_CODEC, true),
                    (c, v) -> c.damageCauseId = v, c -> c.damageCauseId)
            .addValidatorLate(() -> DamageCause.VALIDATOR_CACHE.getValidator().late())
            .add()
            .build();

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        HexVar targets = glyph.readSlot(PhaseGlyphSlots.TARGET, hexContext);
        if (targets == null) {
            LOGGER.atWarning().log("Phase: target required");
            EffectsUtils.fail(glyph, hexContext, null, "Needs a target block");
            return;
        }

        double duration = HexVarUtil.numberOrDefault(
                glyph.readSlot(PhaseGlyphSlots.DURATION, hexContext),
                getSlot(PhaseGlyphSlots.DURATION).getDefaultValue());
        double intensity = HexVarUtil.numberOrDefault(
                glyph.readSlot(PhaseGlyphSlots.INTENSITY, hexContext),
                getSlot(PhaseGlyphSlots.INTENSITY).getDefaultValue());

        CommandBuffer<EntityStore> accessor = hexContext.getAccessor();
        World world = accessor.getExternalData().getWorld();

        var pos = HexVarUtil.blockPosition(targets, accessor);
        if (pos == null) {
            LOGGER.atWarning().log("Phase: target ref unresolved");
            EffectsUtils.fail(glyph, hexContext, targets, "The target is not a position");
            return;
        }

        Vector3i base = BlockAccess.resolveBase(world, pos);
        if (base != null) {
            pos = base;
        }

        int blockId = BlockAccess.blockId(world, pos);
        if (blockId == BlockType.EMPTY_ID) {
            LOGGER.atWarning().log("Phase: target block is empty");
            EffectsUtils.fail(glyph, hexContext, targets, "There is no block here");
            return;
        }

        if (!BlockUtils.canMove(pos, accessor)) {
            EffectsUtils.fail(glyph, hexContext, targets, "This block cannot be phased");
            return;
        }

        BlockType blockType = BlockType.getAssetMap().getAsset(blockId);
        if (blockType == null) {
            LOGGER.atWarning().log("Phase: missing asset BlockType id=%d", blockId);
            EffectsUtils.fail(glyph, hexContext, targets, "This block cannot be phased");
            return;
        }

        int quality = getBlockQuality(blockType);
        if (quality > intensity) {
            LOGGER.atWarning().log("Phase: block quality %d exceeds intensity %.1f", quality, intensity);
            EffectsUtils.fail(glyph, hexContext, targets, "This block needs more intensity");
            return;
        }

        if (!HexProtection.canModifyBlock(world, hexContext.getRootRef(), accessor, pos, BlockAction.BREAK)) {
            EffectsUtils.fizzle(glyph, hexContext, targets, "This block is protected");
            HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
            return;
        }

        phaseOut(glyph, hexContext, targets, pos, blockType, (float) duration);
    }

    private void phaseOut(Glyph glyph, HexContext hexContext, HexVar targets, Vector3i pos, BlockType blockType,
            float duration) {
        var accessor = hexContext.getAccessor();
        var world = accessor.getExternalData().getWorld();
        var rotationIndex = BlockAccess.rotationIndex(world, pos);

        var blockCenter = new Vector3d(pos.x + 0.5, pos.y + 0.5, pos.z + 0.5);
        var holder = HexConstructSpawner.createWithState(
                accessor, hexContext, glyph, PhaseGlyph.TYPE, blockCenter,
                new PhaseState(glyph.getNextLinks(), crushDamageImpact,
                        damageCauseId));
        if (holder == null) {
            return;
        }

        var blockEntity = BlockAccess.takeBlockEntity(world, pos);

        if (!BlockAccess.clearBlock(world, pos, SetBlockSettings.NO_SEND_PARTICLES)) {
            BlockAccess.putBlockEntity(world, pos, blockType, rotationIndex, blockEntity);
            LOGGER.atWarning().log("Phase: could not clear target block");
            EffectsUtils.fail(glyph, hexContext, targets, "This block could not be moved");
            return;
        }

        var phasedBlocks = new ArrayList<PhasedBlock>();
        phasedBlocks.add(new PhasedBlock(pos, blockType.getId(), rotationIndex, blockEntity));

        EffectsUtils.render(EffectSlot.Start, this, hexContext, blockCenter, accessor);

        glyph.writeOutput(new BlockVar(pos), hexContext);

        holder.addComponent(PhaseComponent.getComponentType(),
                new PhaseComponent(phasedBlocks, duration));

        var phaseRef = accessor.addEntity(holder, AddReason.SPAWN);

        var immediate = glyph.getSlot(PhaseGlyphSlots.IMMEDIATE);
        if (immediate != null && immediate.getLinks().length > 0) {
            var immediateCtx = hexContext.branch();
            HexExecuter.continueExecution(Arrays.asList(immediate.getLinks()), immediateCtx);
        }

        hexContext.addDependency(phaseRef);

        LOGGER.atFine().log("phase: phased block for %.1f seconds", duration);
    }

    private int getBlockQuality(BlockType blockType) {
        BlockGathering gathering = blockType.getGathering();
        if (gathering == null)
            return 0;
        var breaking = gathering.getBreaking();
        if (breaking == null)
            return 0;
        return breaking.getQuality();
    }
}
