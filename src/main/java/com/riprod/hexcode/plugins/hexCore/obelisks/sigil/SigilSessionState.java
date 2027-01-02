package com.riprod.hexcode.plugins.hexCore.obelisks.sigil;

import javax.annotation.Nullable;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.pedestal.interfaces.SessionState;

public class SigilSessionState implements SessionState {

    private boolean unlocked;
    private boolean captureArmed;
    private Ref<EntityStore> displayRef;

    public boolean isUnlocked() {
        return unlocked;
    }

    public void setUnlocked(boolean unlocked) {
        this.unlocked = unlocked;
    }

    public boolean isCaptureArmed() {
        return captureArmed;
    }

    public void setCaptureArmed(boolean captureArmed) {
        this.captureArmed = captureArmed;
    }

    @Nullable
    public Ref<EntityStore> getDisplayRef() {
        return displayRef;
    }

    public void setDisplayRef(@Nullable Ref<EntityStore> displayRef) {
        this.displayRef = displayRef;
    }

    @Override
    public void onHexReplaced() {
        this.unlocked = false;
    }

    @Override
    public void onTeardown(CommandBuffer<EntityStore> buffer) {
        SigilDisplay.despawn(buffer, this);
    }
}
