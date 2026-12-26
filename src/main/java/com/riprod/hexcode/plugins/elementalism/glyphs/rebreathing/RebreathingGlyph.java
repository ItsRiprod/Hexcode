package com.riprod.hexcode.plugins.elementalism.glyphs.rebreathing;

import java.util.Arrays;
import java.util.Objects;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.EntityEffect;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.OverlapBehavior;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.core.common.construct.system.HexConstructSpawner;
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.variables.EntityVar;
import com.riprod.hexcode.core.common.protection.HexProtection;
import com.riprod.hexcode.plugins.elementalism.charge.ElementalComponent;
import com.riprod.hexcode.plugins.elementalism.composite.CompositeResolver;
import com.riprod.hexcode.plugins.elementalism.element.ElementAsset;
import com.riprod.hexcode.plugins.elementalism.element.ElementTierIndex;
import com.riprod.hexcode.plugins.elementalism.status.ElementStatuses;
import com.riprod.hexcode.plugins.elementalism.status.StatusAsset;
import com.riprod.hexcode.utils.VfxUtil;

public class RebreathingGlyph extends GlyphAsset {

    public static final String TYPE = "Rebreathing";

    private String element = "Water";
    private String tier = "Douse";
    private String status = "Wet";
    private float statusDuration = 1.5f;
    private String effectId = "Hexcode_Rebreathing";
    private float duration = 10f;
    private float chargeForHalfBonus = 40f;

    public static final BuilderCodec<RebreathingGlyph> CODEC = BuilderCodec
            .builder(RebreathingGlyph.class, RebreathingGlyph::new, GlyphAsset.ABSTRACT_CODEC)
            .append(new KeyedCodec<>("Element", Codec.STRING, true),
                    (c, v) -> c.element = v, c -> c.element)
            .addValidatorLate(() -> ElementAsset.VALIDATOR_CACHE.getValidator().late())
            .documentation("Element whose surplus charge lengthens the breath")
            .add()
            .append(new KeyedCodec<>("Tier", Codec.STRING, true),
                    (c, v) -> c.tier = v, c -> c.tier)
            .addValidatorLate(() -> ElementTierIndex.VALIDATOR_CACHE.getValidator().late())
            .documentation("Tier the soak counts as for composites")
            .add()
            .append(new KeyedCodec<>("Status", Codec.STRING, true),
                    (c, v) -> c.status = v, c -> c.status)
            .addValidatorLate(() -> StatusAsset.VALIDATOR_CACHE.getValidator().late())
            .add()
            .append(new KeyedCodec<>("StatusDuration", Codec.FLOAT, true),
                    (c, v) -> c.statusDuration = v, c -> c.statusDuration)
            .addValidator(Validators.greaterThan(0.0f))
            .documentation("Seconds of the status. Keep it under the status damage interval so the target is not hurt")
            .add()
            .append(new KeyedCodec<>("Effect", EntityEffect.CHILD_ASSET_CODEC, true),
                    (c, v) -> c.effectId = v, c -> c.effectId)
            .addValidatorLate(() -> EntityEffect.VALIDATOR_CACHE.getValidator().late())
            .add()
            .append(new KeyedCodec<>("Duration", Codec.FLOAT, true),
                    (c, v) -> c.duration = v, c -> c.duration)
            .addValidator(Validators.greaterThan(0.0f))
            .add()
            .append(new KeyedCodec<>("ChargeForHalfBonus", Codec.FLOAT, true),
                    (c, v) -> c.chargeForHalfBonus = v, c -> c.chargeForHalfBonus)
            .addValidator(Validators.greaterThan(0.0f))
            .documentation("Charge above the last reached tier that gives half of the maximum bonus, which is double duration")
            .add()
            .build();

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        var accessor = hexContext.getAccessor();
        var targetVar = glyph.readSlot(RebreathingGlyphSlots.TARGET, hexContext);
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

        var surplus = hexContext.get(ElementalComponent.TYPE).popSurplus(element);
        var seconds = duration * (1f + surplus / (surplus + chargeForHalfBonus));
        HexConstructSpawner.abortExisting(accessor, target, TYPE);
        if (!VfxUtil.applyBoundedEffect(hexContext, target, glyph, effectId, seconds, OverlapBehavior.OVERWRITE)) {
            EffectsUtils.fizzle(glyph, hexContext, entityVar, "This target is immune");
            HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
            return;
        }
        soak(target, hexContext, accessor);

        if (HexConstructSpawner.applyWithState(accessor, target, hexContext, glyph, TYPE,
                new RebreathingState(seconds, effectId, glyph.getNextLinks())) == null) {
            VfxUtil.removeEffect(accessor, target, effectId);
            return;
        }

        if (glyph.hasLinks(RebreathingGlyphSlots.IMMEDIATE)) {
            HexExecuter.continueExecution(
                    Arrays.asList(glyph.getSlot(RebreathingGlyphSlots.IMMEDIATE).getLinks()), hexContext.branch());
        }
    }

    private void soak(Ref<EntityStore> target, HexContext hexContext, CommandBuffer<EntityStore> accessor) {
        var caster = hexContext.getRootRef();
        if (!HexProtection.canAffectEntity(accessor.getExternalData().getWorld(), caster, accessor, target)) {
            return;
        }
        var incoming = Objects.requireNonNull(ElementTierIndex.getTier(tier), "Rebreathing tier is not loaded");
        var composites = CompositeResolver.resolveEntity(target, incoming, hexContext, accessor);
        if (composites.incomingApplies()) {
            var owner = caster != null && caster.isValid() ? caster : null;
            ElementStatuses.applyEntity(target, status, statusDuration, owner, accessor);
        }
        var center = EffectsUtils.entityCenter(target, accessor);
        if (center != null) {
            EffectsUtils.render(EffectSlot.Entity, composites.landing(incoming), center, null, 1.0f, null, accessor);
        }
    }
}
