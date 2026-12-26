package com.riprod.hexcode.plugins.elementalism.glyphs.bolt;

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

public class BoltGlyph extends GlyphAsset {

    public static final String TYPE = "Bolt";

    private String damageCause = "Lightning";
    private float damage = 5f;

    public static final BuilderCodec<BoltGlyph> CODEC = BuilderCodec
            .builder(BoltGlyph.class, BoltGlyph::new, GlyphAsset.ABSTRACT_CODEC)
            .append(new KeyedCodec<>("DamageCause", DamageCause.CHILD_ASSET_CODEC, true),
                    (c, v) -> c.damageCause = v, c -> c.damageCause)
            .addValidatorLate(() -> DamageCause.VALIDATOR_CACHE.getValidator().late())
            .add()
            .append(new KeyedCodec<>("Damage", Codec.FLOAT, true),
                    (c, v) -> c.damage = v, c -> c.damage)
            .addValidator(Validators.greaterThanOrEqual(0.0f))
            .add()
            .build();

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        var accessor = hexContext.getAccessor();
        var targetVar = glyph.readSlot(BoltGlyphSlots.TARGET, hexContext);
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
        var caster = hexContext.getRootRef();
        var source = caster != null && caster.isValid() ? new Damage.EntitySource(caster) : Damage.NULL_SOURCE;
        var hit = new Damage(source, DamageCause.getAssetMap().getAsset(damageCause), damage);
        DamageSystems.executeDamage(target, accessor, hit);

        if (hit.isCancelled()) {
            EffectsUtils.fizzle(glyph, hexContext, targetVar, "The target took no damage");
            return;
        }

        var center = EffectsUtils.entityCenter(target, accessor);
        if (center != null) {
            EffectsUtils.render(EffectSlot.Entity, this, hexContext, center, accessor);
        }
    }
}
