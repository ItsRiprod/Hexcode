package com.riprod.hexcode.plugins.elementalism.glyphs.freeze;

import java.util.Arrays;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.core.common.construct.system.HexConstructSpawner;
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.variables.EntityVar;
import com.riprod.hexcode.core.common.protection.HexProtection;
import com.riprod.hexcode.plugins.elementalism.status.ElementStatuses;
import com.riprod.hexcode.plugins.elementalism.status.StatusAsset;

public class FreezeGlyph extends GlyphAsset {

    public static final String TYPE = "Freeze";

    private String status = "Slow";
    private float duration = 2f;

    public static final BuilderCodec<FreezeGlyph> CODEC = BuilderCodec
            .builder(FreezeGlyph.class, FreezeGlyph::new, GlyphAsset.ABSTRACT_CODEC)
            .append(new KeyedCodec<>("Status", Codec.STRING, true),
                    (c, v) -> c.status = v, c -> c.status)
            .addValidatorLate(() -> StatusAsset.VALIDATOR_CACHE.getValidator().late())
            .add()
            .append(new KeyedCodec<>("Duration", Codec.FLOAT, true),
                    (c, v) -> c.duration = v, c -> c.duration)
            .addValidator(Validators.greaterThan(0.0f))
            .add()
            .build();

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        var accessor = hexContext.getAccessor();
        var targetVar = glyph.readSlot(FreezeGlyphSlots.TARGET, hexContext);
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

        var caster = hexContext.getRootRef();
        if (!HexProtection.canAffectEntity(accessor.getExternalData().getWorld(), caster, accessor, target)) {
            EffectsUtils.fizzle(glyph, hexContext, entityVar, "This target is protected");
            HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
            return;
        }

        var owner = caster != null && caster.isValid() ? caster : null;
        if (!ElementStatuses.applyEntity(target, status, duration, owner, accessor)) {
            EffectsUtils.fizzle(glyph, hexContext, entityVar, "This target is immune");
            HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
            return;
        }

        var center = EffectsUtils.entityCenter(target, accessor);
        if (center != null) {
            EffectsUtils.render(EffectSlot.Entity, this, hexContext, center, accessor);
        }

        HexConstructSpawner.abortExisting(accessor, target, TYPE);
        if (HexConstructSpawner.applyWithState(accessor, target, hexContext, glyph, TYPE,
                new FreezeState(duration, status, glyph.getNextLinks())) == null) {
            return;
        }

        if (glyph.hasLinks(FreezeGlyphSlots.IMMEDIATE)) {
            HexExecuter.continueExecution(
                    Arrays.asList(glyph.getSlot(FreezeGlyphSlots.IMMEDIATE).getLinks()), hexContext.branch());
        }
    }
}
