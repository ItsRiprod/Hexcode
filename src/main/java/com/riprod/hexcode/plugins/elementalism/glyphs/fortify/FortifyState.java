package com.riprod.hexcode.plugins.elementalism.glyphs.fortify;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.riprod.hexcode.core.common.construct.state.ConstructState;
import com.riprod.hexcode.core.common.glyphs.variables.EntityVar;

public class FortifyState implements ConstructState {

    @Nullable
    private final String effectId;
    private float remainingDuration;
    private List<String> nextGlyphIds;
    private boolean consumed;
    @Nullable
    private EntityVar attacker;

    public FortifyState(float remainingDuration, @Nullable String effectId, @Nonnull List<String> nextGlyphIds) {
        this.remainingDuration = remainingDuration;
        this.effectId = effectId;
        this.nextGlyphIds = nextGlyphIds;
    }

    @Nullable
    public String getEffectId() {
        return effectId;
    }

    public void tick(float dt) {
        remainingDuration -= dt;
    }

    public boolean isExpired() {
        return remainingDuration <= 0f;
    }

    public boolean isConsumed() {
        return consumed;
    }

    public void consume(@Nullable EntityVar attacker) {
        this.consumed = true;
        this.attacker = attacker;
    }

    @Nullable
    public EntityVar getAttacker() {
        return attacker;
    }

    public List<String> getNextGlyphIds() {
        return nextGlyphIds;
    }

    public void setNextGlyphIds(@Nonnull List<String> nextGlyphIds) {
        this.nextGlyphIds = nextGlyphIds;
    }

    @Override
    public FortifyState copy() {
        var copy = new FortifyState(remainingDuration, effectId, new ArrayList<>(nextGlyphIds));
        copy.consumed = consumed;
        copy.attacker = attacker != null ? (EntityVar) attacker.copy() : null;
        return copy;
    }
}
