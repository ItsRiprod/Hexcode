package com.riprod.hexcode.plugins.elementalism.glyphs.healthsurge;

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
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.variables.EntityVar;

public class HealthSurgeGlyph extends GlyphAsset {

    public static final String TYPE = "HealthSurge";

    private float heal = 6f;

    public static final BuilderCodec<HealthSurgeGlyph> CODEC = BuilderCodec
            .builder(HealthSurgeGlyph.class, HealthSurgeGlyph::new, GlyphAsset.ABSTRACT_CODEC)
            .append(new KeyedCodec<>("Heal", Codec.FLOAT, true),
                    (c, v) -> c.heal = v, c -> c.heal)
            .addValidator(Validators.greaterThanOrEqual(0.0f))
            .add()
            .build();

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        var accessor = hexContext.getAccessor();
        var target = glyph.readSlot(HealthSurgeGlyphSlots.TARGET, hexContext) instanceof EntityVar entityVar
                ? entityVar.getRef(accessor)
                : null;
        if (target != null && target.isValid()) {
            heal(target, hexContext, accessor);
        }
        HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
    }

    private void heal(Ref<EntityStore> target, HexContext hexContext, CommandBuffer<EntityStore> accessor) {
        var stats = accessor.getComponent(target, EntityStatMap.getComponentType());
        if (stats == null) {
            return;
        }
        stats.addStatValue(DefaultEntityStatTypes.getHealth(), heal);
        var center = EffectsUtils.entityCenter(target, accessor);
        if (center != null) {
            EffectsUtils.render(EffectSlot.Entity, this, hexContext, center, accessor);
        }
    }
}
