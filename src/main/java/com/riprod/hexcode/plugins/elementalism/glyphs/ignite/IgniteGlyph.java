package com.riprod.hexcode.plugins.elementalism.glyphs.ignite;

import java.util.Arrays;
import java.util.Objects;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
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

public class IgniteGlyph extends GlyphAsset {

    public static final String TYPE = "Ignite";

    private String element = "Fire";
    private String tier = "Ignite";
    private String status = "Burning";
    private float duration = 2.2f;
    private float chargeForHalfBonus = 40f;

    public static final BuilderCodec<IgniteGlyph> CODEC = BuilderCodec
            .builder(IgniteGlyph.class, IgniteGlyph::new, GlyphAsset.ABSTRACT_CODEC)
            .append(new KeyedCodec<>("Element", Codec.STRING, true),
                    (c, v) -> c.element = v, c -> c.element)
            .addValidatorLate(() -> ElementAsset.VALIDATOR_CACHE.getValidator().late())
            .documentation("Element whose surplus charge lengthens the burn")
            .add()
            .append(new KeyedCodec<>("Tier", Codec.STRING, true),
                    (c, v) -> c.tier = v, c -> c.tier)
            .addValidatorLate(() -> ElementTierIndex.VALIDATOR_CACHE.getValidator().late())
            .documentation("Tier the burn counts as for composites")
            .add()
            .append(new KeyedCodec<>("Status", Codec.STRING, true),
                    (c, v) -> c.status = v, c -> c.status)
            .addValidatorLate(() -> StatusAsset.VALIDATOR_CACHE.getValidator().late())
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
        var targetVar = glyph.readSlot(IgniteGlyphSlots.TARGET, hexContext);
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

        var surplus = hexContext.get(ElementalComponent.TYPE).popSurplus(element);
        var seconds = duration * (1f + surplus / (surplus + chargeForHalfBonus));
        if (!ignite(target, seconds, hexContext, accessor)) {
            EffectsUtils.fizzle(glyph, hexContext, entityVar, "The target could not be ignited");
            HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
            return;
        }

        HexConstructSpawner.abortExisting(accessor, target, TYPE);
        if (HexConstructSpawner.applyWithState(accessor, target, hexContext, glyph, TYPE,
                new IgniteState(seconds, status, glyph.getNextLinks())) == null) {
            return;
        }

        if (glyph.hasLinks(IgniteGlyphSlots.IMMEDIATE)) {
            HexExecuter.continueExecution(
                    Arrays.asList(glyph.getSlot(IgniteGlyphSlots.IMMEDIATE).getLinks()), hexContext.branch());
        }
    }

    private boolean ignite(Ref<EntityStore> target, float seconds, HexContext hexContext,
            CommandBuffer<EntityStore> accessor) {
        var incoming = Objects.requireNonNull(ElementTierIndex.getTier(tier), "Ignite tier is not loaded");
        var caster = hexContext.getRootRef();
        var owner = caster != null && caster.isValid() ? caster : null;

        var composites = CompositeResolver.resolveEntity(target, incoming, hexContext, accessor);
        var applied = composites.incomingApplies()
                && ElementStatuses.applyEntity(target, status, seconds, owner, accessor);

        var center = applied || !composites.fired().isEmpty() ? EffectsUtils.entityCenter(target, accessor) : null;
        if (center != null) {
            EffectsUtils.render(EffectSlot.Entity, composites.landing(incoming), center, null, 1.0f, null, accessor);
        }
        return applied;
    }
}
