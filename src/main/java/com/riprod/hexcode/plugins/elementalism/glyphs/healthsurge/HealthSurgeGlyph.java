package com.riprod.hexcode.plugins.elementalism.glyphs.healthsurge;

import java.util.Objects;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.variables.EntityVar;
import com.riprod.hexcode.plugins.elementalism.components.assets.ElementStageIndex;
import com.riprod.hexcode.plugins.elementalism.utils.LandingUtils;

public class HealthSurgeGlyph extends GlyphAsset {

    public static final String TYPE = "HealthSurge";

    private String stage;
    private float heal = 6f;

    public static final BuilderCodec<HealthSurgeGlyph> CODEC = BuilderCodec
            .builder(HealthSurgeGlyph.class, HealthSurgeGlyph::new, GlyphAsset.ABSTRACT_CODEC)
            .append(new KeyedCodec<>("Stage", Codec.STRING, true),
                    (c, v) -> c.stage = v, c -> c.stage)
            .addValidator(Validators.nonNull())
            .addValidatorLate(() -> ElementStageIndex.VALIDATOR_CACHE.getValidator().late())
            .documentation("Stage the heal counts as for synergies")
            .add()
            .append(new KeyedCodec<>("Heal", Codec.FLOAT, true),
                    (c, v) -> c.heal = v, c -> c.heal)
            .addValidator(Validators.greaterThanOrEqual(0.0f))
            .add()
            .build();

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        var accessor = hexContext.getAccessor();
        var targetVar = glyph.readSlot(HealthSurgeGlyphSlots.TARGET, hexContext);
        if (targetVar instanceof EntityVar entityVar) {
            var target = entityVar.getRef(accessor);
            if (target != null && target.isValid()) {
                heal(glyph, entityVar, target, hexContext, accessor);
            }
        } else {
            EffectsUtils.fizzle(glyph, hexContext, targetVar, "The target must be a creature");
        }
        HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
    }

    private void heal(Glyph glyph, EntityVar targetVar, Ref<EntityStore> target, HexContext hexContext,
            CommandBuffer<EntityStore> accessor) {
        var stats = accessor.getComponent(target, EntityStatMap.getComponentType());
        if (stats == null) {
            EffectsUtils.fizzle(glyph, hexContext, targetVar, "This target cannot be healed");
            return;
        }
        var incoming = Objects.requireNonNull(ElementStageIndex.getStage(stage), "HealthSurge stage is not loaded");
        LandingUtils.onEntity(incoming, target, hexContext.getRootRef(), accessor,
                EffectsUtils.resolve(this, hexContext), strength -> {
                    stats.addStatValue(DefaultEntityStatTypes.getHealth(), heal * strength);
                    return true;
                });
    }
}
