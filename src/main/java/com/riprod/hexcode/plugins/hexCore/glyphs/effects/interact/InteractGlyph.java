package com.riprod.hexcode.plugins.hexCore.glyphs.effects.interact;

import org.joml.Vector3i;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.api.imbuement.ImbuedBlockActivator;
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.variables.BlockVar;
import com.riprod.hexcode.core.common.glyphs.variables.EntityVar;
import com.riprod.hexcode.core.common.glyphs.variables.HexVar;
import com.riprod.hexcode.utils.HexVarUtil;
import com.riprod.hexcode.utils.LogScopes;
import com.riprod.hexcode.utils.UseInteractionUtils;

public class InteractGlyph extends GlyphAsset {
    private static final HytaleLogger LOGGER = HytaleLogger.get(LogScopes.GLYPH);

    public static final String TYPE = "Interact";

    public static final BuilderCodec<InteractGlyph> CODEC = BuilderCodec
            .builder(InteractGlyph.class, InteractGlyph::new, GlyphAsset.ABSTRACT_CODEC)
            .build();

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        var target = glyph.readSlot(InteractGlyphSlots.TARGET, hexContext);
        if (target == null) {
            EffectsUtils.fail(glyph, hexContext, null, "Needs a target");
            return;
        }

        var accessor = hexContext.getAccessor();
        if (target instanceof EntityVar entity) {
            useEntity(glyph, entity, hexContext, accessor);
        } else {
            var block = HexVarUtil.blockPosition(target, accessor);
            if (block == null) {
                EffectsUtils.fail(glyph, hexContext, target, "The target must be an entity or a place");
                return;
            }
            useBlock(glyph, block, hexContext, accessor);
        }
        HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
    }

    private void useEntity(Glyph glyph, EntityVar entity, HexContext hexContext, CommandBuffer<EntityStore> accessor) {
        var position = entity.position(accessor);
        if (position == null) {
            return;
        }
        EffectsUtils.render(EffectSlot.Entity, this, hexContext, position, accessor);
        var outcome = UseInteractionUtils.useEntity(accessor, hexContext.getRootRef(), entity.getRef(accessor));
        fizzleOn(outcome, glyph, entity, hexContext);
        LOGGER.atFine().log("interact: used %s (outcome=%s)", entity.describe(), outcome);
    }

    private void useBlock(Glyph glyph, Vector3i block, HexContext hexContext, CommandBuffer<EntityStore> accessor) {
        EffectsUtils.render(EffectSlot.Block, this, hexContext, EffectsUtils.blockCenter(block), accessor);

        var output = new BlockVar(block);
        var world = accessor.getExternalData().getWorld();
        var activation = ImbuedBlockActivator.tryConsume(world, block, hexContext.getRootRef(), accessor);
        if (!activation.isReady()) {
            var outcome = UseInteractionUtils.useBlock(accessor, hexContext.getRootRef(), world, block, null);
            fizzleOn(outcome, glyph, output, hexContext);
            LOGGER.atFine().log("interact: used %s (outcome=%s)", output.describe(), outcome);
        }

        glyph.writeOutput(output, hexContext);
    }

    private static void fizzleOn(UseInteractionUtils.Outcome outcome, Glyph glyph, HexVar target,
            HexContext hexContext) {
        var reason = switch (outcome) {
            case TOO_FAR -> "This is too far away to use";
            case REFUSED -> "This cannot be used here";
            case STARTED, UNAVAILABLE -> null;
        };
        if (reason != null) {
            EffectsUtils.fizzle(glyph, hexContext, target, reason);
        }
    }
}
