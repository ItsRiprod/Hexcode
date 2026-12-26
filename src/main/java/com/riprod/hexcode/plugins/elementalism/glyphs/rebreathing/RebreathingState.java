package com.riprod.hexcode.plugins.elementalism.glyphs.rebreathing;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nonnull;

import com.riprod.hexcode.core.common.construct.state.ConstructState;

public class RebreathingState implements ConstructState {

    private final String effectId;
    private float remainingDuration;
    private List<String> nextGlyphIds;

    public RebreathingState(float remainingDuration, @Nonnull String effectId, @Nonnull List<String> nextGlyphIds) {
        this.remainingDuration = remainingDuration;
        this.effectId = effectId;
        this.nextGlyphIds = nextGlyphIds;
    }

    public String getEffectId() {
        return effectId;
    }

    public void tick(float dt) {
        remainingDuration -= dt;
    }

    public boolean isExpired() {
        return remainingDuration <= 0f;
    }

    public List<String> getNextGlyphIds() {
        return nextGlyphIds;
    }

    public void setNextGlyphIds(@Nonnull List<String> nextGlyphIds) {
        this.nextGlyphIds = nextGlyphIds;
    }

    @Override
    public RebreathingState copy() {
        return new RebreathingState(remainingDuration, effectId, new ArrayList<>(nextGlyphIds));
    }
}
