package com.riprod.hexcode.core.common.glyphs.plugin;

public final class GlyphPluginState {
    private boolean override;
    private boolean failed;

    public void override() {
        this.override = true;
    }

    public void fail() {
        this.failed = true;
    }

    public boolean isOverride() {
        return this.override;
    }

    public boolean isFailed() {
        return this.failed;
    }
}
