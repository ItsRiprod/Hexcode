package com.riprod.hexcode.plugins.elementalism.glyphs.scorch;

import java.util.Objects;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageSystems;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.variables.EntityVar;
import com.riprod.hexcode.plugins.elementalism.charge.ElementalComponent;
import com.riprod.hexcode.plugins.elementalism.composite.CompositeResolver;
import com.riprod.hexcode.plugins.elementalism.element.ElementAsset;
import com.riprod.hexcode.plugins.elementalism.element.ElementTierIndex;
import com.riprod.hexcode.plugins.elementalism.status.ElementStatuses;
import com.riprod.hexcode.plugins.elementalism.status.StatusAsset;

public class ScorchGlyph extends GlyphAsset {

    public static final String TYPE = "Scorch";

    private String element = "Fire";
    private String tier = "Ignite";
    private String damageCause = "Fire";
    private float damage = 3f;
    private String status = "Burning";
    private float statusDuration = 1.2f;
    private float chargeForHalfBonus = 40f;

    public static final BuilderCodec<ScorchGlyph> CODEC = BuilderCodec
            .builder(ScorchGlyph.class, ScorchGlyph::new, GlyphAsset.ABSTRACT_CODEC)
            .append(new KeyedCodec<>("Element", Codec.STRING, true),
                    (c, v) -> c.element = v, c -> c.element)
            .addValidatorLate(() -> ElementAsset.VALIDATOR_CACHE.getValidator().late())
            .documentation("Element whose surplus charge strengthens the hit")
            .add()
            .append(new KeyedCodec<>("Tier", Codec.STRING, true),
                    (c, v) -> c.tier = v, c -> c.tier)
            .addValidatorLate(() -> ElementTierIndex.VALIDATOR_CACHE.getValidator().late())
            .documentation("Tier the hit counts as for composites")
            .add()
            .append(new KeyedCodec<>("DamageCause", DamageCause.CHILD_ASSET_CODEC, true),
                    (c, v) -> c.damageCause = v, c -> c.damageCause)
            .addValidatorLate(() -> DamageCause.VALIDATOR_CACHE.getValidator().late())
            .add()
            .append(new KeyedCodec<>("Damage", Codec.FLOAT, true),
                    (c, v) -> c.damage = v, c -> c.damage)
            .addValidator(Validators.greaterThanOrEqual(0.0f))
            .add()
            .append(new KeyedCodec<>("Status", Codec.STRING, true),
                    (c, v) -> c.status = v, c -> c.status)
            .addValidatorLate(() -> StatusAsset.VALIDATOR_CACHE.getValidator().late())
            .add()
            .append(new KeyedCodec<>("StatusDuration", Codec.FLOAT, true),
                    (c, v) -> c.statusDuration = v, c -> c.statusDuration)
            .addValidator(Validators.greaterThan(0.0f))
            .add()
            .append(new KeyedCodec<>("ChargeForHalfBonus", Codec.FLOAT, true),
                    (c, v) -> c.chargeForHalfBonus = v, c -> c.chargeForHalfBonus)
            .addValidator(Validators.greaterThan(0.0f))
            .documentation("Charge above the last reached tier that gives half of the maximum bonus, which is double damage")
            .add()
            .build();

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        var accessor = hexContext.getAccessor();
        var targetVar = glyph.readSlot(ScorchGlyphSlots.TARGET, hexContext);
        if (targetVar instanceof EntityVar entityVar) {
            var target = entityVar.getRef(accessor);
            if (target != null && target.isValid()) {
                strike(glyph, entityVar, target, hexContext, accessor);
            }
        } else {
            EffectsUtils.fizzle(glyph, hexContext, targetVar, "The target must be a creature");
        }
        HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
    }

    private void strike(Glyph glyph, EntityVar targetVar, Ref<EntityStore> target, HexContext hexContext,
            CommandBuffer<EntityStore> accessor) {
        var incoming = Objects.requireNonNull(ElementTierIndex.getTier(tier), "Scorch tier is not loaded");
        var surplus = hexContext.get(ElementalComponent.TYPE).popSurplus(element);
        var boost = 1f + surplus / (surplus + chargeForHalfBonus);

        var composites = CompositeResolver.resolveEntity(target, incoming, hexContext, accessor);
        var landed = !composites.fired().isEmpty();
        if (!composites.incomingApplies()) {
            EffectsUtils.fizzle(glyph, hexContext, targetVar, "Another element on the target cancelled this");
        } else if (burn(target, damage * boost, hexContext, accessor)) {
            landed = true;
        } else {
            EffectsUtils.fizzle(glyph, hexContext, targetVar, "The target took no damage");
        }

        var center = landed ? EffectsUtils.entityCenter(target, accessor) : null;
        if (center != null) {
            EffectsUtils.render(EffectSlot.Entity, composites.landing(incoming), center, null, 1.0f, null, accessor);
        }
    }

    private boolean burn(Ref<EntityStore> target, float amount, HexContext hexContext,
            CommandBuffer<EntityStore> accessor) {
        var caster = hexContext.getRootRef();
        var owner = caster != null && caster.isValid() ? caster : null;
        var hit = new Damage(owner != null ? new Damage.EntitySource(owner) : Damage.NULL_SOURCE,
                DamageCause.getAssetMap().getAsset(damageCause), amount);
        DamageSystems.executeDamage(target, accessor, hit);
        if (hit.isCancelled()) {
            return false;
        }
        ElementStatuses.applyEntity(target, status, statusDuration, owner, accessor);
        return true;
    }
}
