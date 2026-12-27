package com.riprod.hexcode.plugins.hexCore.glyphs.effects.growth;

import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;

import org.joml.Vector3i;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.EntityEffect;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.OverlapBehavior;
import com.hypixel.hytale.server.core.entity.effect.EffectControllerComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.construct.system.HexConstructSpawner;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.component.Slot;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.variables.BlockVar;
import com.riprod.hexcode.core.common.glyphs.variables.EntityVar;
import com.riprod.hexcode.core.common.glyphs.variables.HexVar;
import com.riprod.hexcode.plugins.hexCore.glyphs.effects.growth.utils.GrowthUtils;
import com.riprod.hexcode.utils.BlockAccess;
import com.riprod.hexcode.utils.HexVarUtil;
import com.riprod.hexcode.utils.LogScopes;

public class GrowthGlyph extends GlyphAsset {
    private static final HytaleLogger LOGGER = HytaleLogger.get(LogScopes.GLYPH);

    public static final String TYPE = "Growth";

    private double minAmount = 1.0;
    private double maxAmount = 20.0;
    private double stagesReferenceAmount = 5.0;
    private int bonemealRadius = 2;
    private float bonemealChance = 0.35f;
    private int attemptsFloor = 3;
    private double attemptsPerAmount = 1.5;
    private String growthEffectId = "Hexcode_Growth";
    private String[] vegetationBlocks = {
            "Plant_Grass_Lush_Short",
            "Plant_Grass_Lush",
            "Plant_Grass_Lush_Tall",
            "Plant_Flower_Common_Lime",
            "Plant_Fern",
            "Plant_Flower_Common_Blue",
            "Plant_Flower_Common_Pink"
    };
    private String[] grassDirtPrefixes = { "Soil_Grass", "Soil_Dirt" };

    public static final BuilderCodec<GrowthGlyph> CODEC = BuilderCodec
            .builder(GrowthGlyph.class, GrowthGlyph::new, GlyphAsset.ABSTRACT_CODEC)
            .append(new KeyedCodec<>("MinAmount", Codec.DOUBLE, true),
                    (c, v) -> c.minAmount = v, c -> c.minAmount)
            .add()
            .append(new KeyedCodec<>("MaxAmount", Codec.DOUBLE, true),
                    (c, v) -> c.maxAmount = v, c -> c.maxAmount)
            .add()
            .append(new KeyedCodec<>("StagesReferenceAmount", Codec.DOUBLE, true),
                    (c, v) -> c.stagesReferenceAmount = v, c -> c.stagesReferenceAmount)
            .add()
            .append(new KeyedCodec<>("BonemealRadius", Codec.INTEGER, true),
                    (c, v) -> c.bonemealRadius = v, c -> c.bonemealRadius)
            .add()
            .append(new KeyedCodec<>("BonemealChance", Codec.FLOAT, true),
                    (c, v) -> c.bonemealChance = v, c -> c.bonemealChance)
            .add()
            .append(new KeyedCodec<>("AttemptsFloor", Codec.INTEGER, true),
                    (c, v) -> c.attemptsFloor = v, c -> c.attemptsFloor)
            .add()
            .append(new KeyedCodec<>("AttemptsPerAmount", Codec.DOUBLE, true),
                    (c, v) -> c.attemptsPerAmount = v, c -> c.attemptsPerAmount)
            .add()
            .append(new KeyedCodec<>("GrowthEffect", Codec.STRING, true),
                    (c, v) -> c.growthEffectId = v, c -> c.growthEffectId)
            .addValidatorLate(() -> EntityEffect.VALIDATOR_CACHE.getValidator().late())
            .add()
            .append(new KeyedCodec<>("VegetationBlocks", Codec.STRING_ARRAY, true),
                    (c, v) -> c.vegetationBlocks = v, c -> c.vegetationBlocks)
            .addValidatorLate(() -> BlockType.VALIDATOR_CACHE.getArrayValidator().late())
            .add()
            .append(new KeyedCodec<>("GrassDirtPrefixes", Codec.STRING_ARRAY, true),
                    (c, v) -> c.grassDirtPrefixes = v, c -> c.grassDirtPrefixes)
            .add()
            .build();

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        HexVar targets = glyph.readSlot(GrowthGlyphSlots.TARGET, hexContext);
        if (targets == null) {
            EffectsUtils.fizzle(glyph, hexContext, null, "Needs a target");
            HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
            return;
        }

        double amount = Math.max(minAmount, Math.min(maxAmount,
                HexVarUtil.numberOrSlotDefault(
                        glyph.readSlot(GrowthGlyphSlots.AMOUNT, hexContext),
                        getSlot(GrowthGlyphSlots.AMOUNT))));

        CommandBuffer<EntityStore> accessor = hexContext.getAccessor();

        if (targets instanceof EntityVar entityVar) {

            applyToEntity(entityVar, amount, glyph, hexContext, accessor);
            return;
        }

        var block = HexVarUtil.blockPosition(targets, accessor);
        if (block != null) {
            applyToBlock(glyph, block, amount, hexContext, accessor);
        } else {
            EffectsUtils.fizzle(glyph, hexContext, targets, "The target must be a creature or a block");
        }

        HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
    }

    private void applyToEntity(EntityVar entityVar, double amount,
            Glyph glyph, HexContext hexContext,
            CommandBuffer<EntityStore> accessor) {
        Ref<EntityStore> ref = entityVar.getRef(accessor);
        if (ref == null || !ref.isValid()) {
            HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
            return;
        }

        String effectId = growthEffectId;
        EntityEffect growthEffect = EntityEffect.getAssetMap().getAsset(effectId);
        if (growthEffect == null) {
            LOGGER.atWarning().log("growth: %s effect asset not found", effectId);
            HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
            return;
        }

        double duration = HexVarUtil.numberOrSlotDefault(
                glyph.readSlot(GrowthGlyphSlots.DURATION, hexContext),
                getSlot(GrowthGlyphSlots.DURATION));
        float durationSeconds = (float) duration;

        HexConstructSpawner.abortExisting(accessor, ref, GrowthGlyph.TYPE);

        EffectControllerComponent controller = accessor.getComponent(
                ref, EffectControllerComponent.getComponentType());
        if (controller != null) {
            controller.addEffect(ref, growthEffect, durationSeconds,
                    OverlapBehavior.OVERWRITE, accessor);
        }

        TransformComponent tc = accessor.getComponent(ref, TransformComponent.getComponentType());
        if (tc != null) {
            EffectsUtils.render(EffectSlot.Entity, this, hexContext, tc.getPosition(), accessor);
        }

        var state = new GrowthState(durationSeconds, effectId, glyph.getNextLinks());
        HexConstructSpawner.applyWithState(
                accessor, ref, hexContext, glyph, GrowthGlyph.TYPE, state);

        Slot immediate = glyph.getSlot(GrowthGlyphSlots.IMMEDIATE);
        if (immediate != null && immediate.getLinks().length > 0) {
            HexContext immediateCtx = hexContext.branch();
            immediateCtx.setDefaultVariable(entityVar);
            HexExecuter.continueExecution(Arrays.asList(immediate.getLinks()), immediateCtx);
        }

        LOGGER.atFine().log("growth: applied regen buff for %.1fs to entity", durationSeconds);
    }

    private void applyToBlock(Glyph glyph, Vector3i pos, double amount,
            HexContext hexContext, CommandBuffer<EntityStore> accessor) {
        World world = accessor.getExternalData().getWorld();
        BlockType blockType = BlockAccess.blockType(world, pos);
        if (blockType == null)
            return;

        var stages = Math.max(1, (int) (amount / stagesReferenceAmount));
        switch (GrowthUtils.advanceCrop(world, pos, stages, hexContext.getRootRef(), accessor)) {
            case GREW -> EffectsUtils.render(EffectSlot.Block, this, hexContext, EffectsUtils.blockCenter(pos),
                    accessor);
            case PROTECTED -> EffectsUtils.fizzle(glyph, hexContext, new BlockVar(pos), "This block is protected");
            case MATURE -> {
            }
            case UNSUITABLE -> {
                if (GrowthUtils.isGround(blockType, grassDirtPrefixes)) {
                    applyBonemeal(glyph, world, pos, amount, hexContext, accessor);
                } else {
                    EffectsUtils.fizzle(glyph, hexContext, new BlockVar(pos), "Nothing here can grow");
                }
            }
        }
    }

    private void applyBonemeal(Glyph glyph, World world, Vector3i pos, double amount,
            HexContext hexContext, CommandBuffer<EntityStore> accessor) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        int attempts = Math.max(attemptsFloor, (int) (amount * attemptsPerAmount));

        Ref<EntityStore> caster = hexContext.getRootRef();
        boolean blocked = false;
        BlockAccess.Cursor cursor = new BlockAccess.Cursor(world);

        var base = new Vector3i();
        var block = new Vector3i();

        for (int a = 0; a < attempts; a++) {
            int dx = rng.nextInt(-bonemealRadius, bonemealRadius + 1);
            int dz = rng.nextInt(-bonemealRadius, bonemealRadius + 1);
            base.set(pos).add(dx, 0, dz);
            block.set(pos).add(dx, 1, dz);

            if (cursor.blockId(base) == BlockType.EMPTY_ID)
                continue;

            if (rng.nextFloat() > bonemealChance)
                continue;

            var outcome = GrowthUtils.plant(cursor, block, vegetationBlocks, caster, accessor);
            if (outcome == GrowthUtils.Outcome.PROTECTED) {
                blocked = true;
            } else if (outcome == GrowthUtils.Outcome.GREW) {
                EffectsUtils.render(EffectSlot.Block, this, hexContext, EffectsUtils.blockCenter(block), accessor);
            }
        }

        if (blocked) {
            EffectsUtils.fizzle(glyph, hexContext, new BlockVar(pos), "Some blocks here are protected");
        }

        LOGGER.atFine().log("growth: applied bonemeal around %s", pos);
    }
}
