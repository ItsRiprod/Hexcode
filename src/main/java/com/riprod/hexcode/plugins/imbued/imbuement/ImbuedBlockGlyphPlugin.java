package com.riprod.hexcode.plugins.imbued.imbuement;

import java.util.concurrent.TimeUnit;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.logger.HytaleLogger;
import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.api.imbuement.ImbuedBlockActivator;
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.plugin.GlyphPlugin;
import com.riprod.hexcode.core.common.glyphs.plugin.GlyphPluginState;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.variables.BlockVar;
import com.riprod.hexcode.core.common.glyphs.variables.EntityVar;
import com.riprod.hexcode.utils.HexVarUtil;

public class ImbuedBlockGlyphPlugin extends GlyphPlugin {
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    public static final String TYPE = "ImbuedBlock";

    public static final BuilderCodec<ImbuedBlockGlyphPlugin> CODEC = BuilderCodec
            .builder(ImbuedBlockGlyphPlugin.class, ImbuedBlockGlyphPlugin::new, GlyphPlugin.ABSTRACT_CODEC)
            .append(new KeyedCodec<>("TargetSlot", Codec.STRING),
                    (a, v) -> a.targetSlot = v, a -> a.targetSlot)
            .documentation("The slot of the host glyph that holds the block to activate")
            .add()
            .build();

    private String targetSlot;

    @Override
    public boolean applies(Glyph glyph, HexContext hexContext) {
        var asset = GlyphAsset.of(glyph, GlyphAsset.class);
        if (this.targetSlot != null && asset != null && asset.hasSlot(this.targetSlot))
            return true;
        LOGGER.atWarning().atMostEvery(5, TimeUnit.SECONDS)
                .log("glyph plugin %s: glyph %s has no slot %s", getId(), glyph.getGlyphId(), this.targetSlot);
        return false;
    }

    @Override
    public void onExecute(Glyph glyph, HexContext hexContext, GlyphPluginState state) {
        var accessor = hexContext.getAccessor();
        var target = glyph.readSlot(this.targetSlot, hexContext);
        if (target == null || target instanceof EntityVar)
            return;
        var block = HexVarUtil.blockPosition(target, accessor);
        if (block == null)
            return;

        var world = accessor.getExternalData().getWorld();
        var activation = ImbuedBlockActivator.tryConsume(world, block, hexContext.getRootRef(), accessor);
        if (!activation.isReady())
            return;

        EffectsUtils.render(EffectSlot.Block, GlyphAsset.of(glyph, GlyphAsset.class), hexContext,
                EffectsUtils.blockCenter(block), accessor);
        glyph.writeOutput(new BlockVar(block), hexContext);
        state.override();
        HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
    }
}
