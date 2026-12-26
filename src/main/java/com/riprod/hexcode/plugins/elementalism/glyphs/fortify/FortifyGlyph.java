package com.riprod.hexcode.plugins.elementalism.glyphs.fortify;

import java.util.Arrays;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.EntityEffect;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.OverlapBehavior;
import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.core.common.construct.system.HexConstructSpawner;
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.variables.EntityVar;
import com.riprod.hexcode.plugins.elementalism.glyphs.fortify.components.FortifyWardComponent;
import com.riprod.hexcode.utils.VfxUtil;

public class FortifyGlyph extends GlyphAsset {

    public static final String TYPE = "Fortify";

    private String effectId = "Hexcode_Fortify";
    private float duration = 3f;

    public static final BuilderCodec<FortifyGlyph> CODEC = BuilderCodec
            .builder(FortifyGlyph.class, FortifyGlyph::new, GlyphAsset.ABSTRACT_CODEC)
            .append(new KeyedCodec<>("Effect", EntityEffect.CHILD_ASSET_CODEC, true),
                    (c, v) -> c.effectId = v, c -> c.effectId)
            .addValidatorLate(() -> EntityEffect.VALIDATOR_CACHE.getValidator().late())
            .add()
            .append(new KeyedCodec<>("Duration", Codec.FLOAT, true),
                    (c, v) -> c.duration = v, c -> c.duration)
            .addValidator(Validators.greaterThan(0.0f))
            .add()
            .build();

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        var accessor = hexContext.getAccessor();
        var targetVar = glyph.readSlot(FortifyGlyphSlots.TARGET, hexContext);
        if (!(targetVar instanceof EntityVar entityVar)) {
            EffectsUtils.fizzle(glyph, hexContext, targetVar, "The target must be a creature");
            HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
            return;
        }
        var target = entityVar.getRef(accessor);
        if (target == null || !target.isValid()) {
            HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
            return;
        }

        HexConstructSpawner.abortExisting(accessor, target, TYPE);
        var applied = VfxUtil.applyBoundedEffect(hexContext, target, glyph, effectId, duration,
                OverlapBehavior.OVERWRITE);
        if (HexConstructSpawner.applyWithState(accessor, target, hexContext, glyph, TYPE,
                new FortifyState(duration, applied ? effectId : null, glyph.getNextLinks())) == null) {
            VfxUtil.removeEffect(accessor, target, applied ? effectId : null);
            return;
        }
        accessor.putComponent(target, FortifyWardComponent.getComponentType(), new FortifyWardComponent());

        var center = EffectsUtils.entityCenter(target, accessor);
        if (center != null) {
            EffectsUtils.render(EffectSlot.Entity, this, hexContext, center, accessor);
        }

        if (glyph.hasLinks(FortifyGlyphSlots.IMMEDIATE)) {
            var immediateContext = hexContext.branch();
            immediateContext.setDefaultVariable(entityVar);
            HexExecuter.continueExecution(
                    Arrays.asList(glyph.getSlot(FortifyGlyphSlots.IMMEDIATE).getLinks()), immediateContext);
        }
    }
}
