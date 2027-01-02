package com.riprod.hexcode.api.context;

import javax.annotation.Nullable;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.system.EcsEvent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

public class HexContextChangeEvent extends EcsEvent {

    private final Ref<EntityStore> player;
    private final String previousContextId;
    private final String newContextId;

    public HexContextChangeEvent(Ref<EntityStore> player, @Nullable String previousContextId,
            @Nullable String newContextId) {
        this.player = player;
        this.previousContextId = previousContextId;
        this.newContextId = newContextId;
    }

    public Ref<EntityStore> getPlayer() {
        return player;
    }

    @Nullable
    public String getPreviousContextId() {
        return previousContextId;
    }

    @Nullable
    public String getNewContextId() {
        return newContextId;
    }
}
