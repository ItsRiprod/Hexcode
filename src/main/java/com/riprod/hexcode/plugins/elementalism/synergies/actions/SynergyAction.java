package com.riprod.hexcode.plugins.elementalism.synergies.actions;

public interface SynergyAction {
    default boolean supportsEntity() {
        return false;
    }

    default boolean supportsBlock() {
        return false;
    }

    default boolean canApply(SynergyContext context) {
        return true;
    }

    void apply(SynergyContext context);
}
