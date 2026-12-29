package com.riprod.hexcode.plugins.hexCore.contexts.crafting.nodes.slot.trilean;

import javax.annotation.Nullable;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.riprod.hexcode.core.common.effects.registry.GlyphEffects;
import com.riprod.hexcode.core.common.glyphs.component.Slot;
import com.riprod.hexcode.core.common.glyphs.registry.SlotConfig;
import com.riprod.hexcode.core.common.glyphs.variables.HexVar;
import com.riprod.hexcode.core.common.glyphs.variables.NumberVar;

public final class TrileanSlot extends Slot {
    public static final BuilderCodec<TrileanSlot> CODEC = BuilderCodec
            .builder(TrileanSlot.class, TrileanSlot::new, Slot.BASE_CODEC)
            .append(new KeyedCodec<>("State", new EnumCodec<>(TrileanSlotState.class), true),
                    (s, v) -> s.state = v,
                    s -> s.state)
            .add()
            .build();

    @Nullable
    private TrileanSlotState state;

    private transient TrileanSlotConfig config;

    public TrileanSlotState getState() {
        return this.state != null ? this.state : TrileanSlotState.NEUTRAL;
    }

    public void setState(TrileanSlotState state) {
        this.state = state;
    }

    @Override
    public void hydrateFrom(SlotConfig config, String key) {
        super.hydrateFrom(config, key);
        if (config instanceof TrileanSlotConfig booleanConfig) {
            this.config = booleanConfig;
            if (this.state == null) {
                this.state = TrileanSlotState.fromDefault(booleanConfig.getDefaultValue());
            }
        }
    }

    @Override
    public String displayLabel() {
        String stateLabel = this.config != null ? this.config.labelFor(getState()) : null;
        return stateLabel != null ? stateLabel : super.displayLabel();
    }

    @Override
    public String displayDescription() {
        String stateDescription = this.config != null ? this.config.descriptionFor(getState()) : null;
        return stateDescription != null ? stateDescription : super.displayDescription();
    }

    @Override
    @Nullable
    public GlyphEffects displayEffects() {
        var base = super.displayEffects();
        var stateEffects = this.config != null ? this.config.effectsFor(getState()) : null;
        return base != null && stateEffects != null ? base.clone().compose(stateEffects) : base;
    }

    @Override
    @Nullable
    public byte[] encodeState() {
        return this.state != null ? new byte[] { (byte) this.state.ordinal() } : null;
    }

    @Override
    public void decodeState(byte[] state) {
        if (state.length > 0) {
            this.state = TrileanSlotState.fromOrdinal(state[0] & 0xFF);
        }
    }

    @Override
    @Nullable
    public HexVar inlineValue() {
        return this.state != null ? new NumberVar(this.state.value()) : null;
    }

    @Override
    public Slot clone() {
        TrileanSlot copy = new TrileanSlot();
        copyBaseState(copy);
        copy.state = this.state;
        copy.config = this.config;
        return copy;
    }
}
