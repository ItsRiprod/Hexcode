package com.riprod.hexcode.plugins.elementalism.glyphs.ignite;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nonnull;

import com.riprod.hexcode.core.common.construct.state.ConstructState;

public class IgniteState implements ConstructState {

    private final String statusId;
    private float remainingDuration;
    private List<String> nextGlyphIds;

    public IgniteState(float remainingDuration, @Nonnull String statusId, @Nonnull List<String> nextGlyphIds) {
        this.remainingDuration = remainingDuration;
        this.statusId = statusId;
        this.nextGlyphIds = nextGlyphIds;
    }

    public String getStatusId() {
        return statusId;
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
    public IgniteState copy() {
        return new IgniteState(remainingDuration, statusId, new ArrayList<>(nextGlyphIds));
    }
}
