package com.riprod.hexcode.core.common.pedestal.interfaces;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

public interface SessionState {

    default void onHexReplaced() {
    }

    default void onTeardown(CommandBuffer<EntityStore> buffer) {
    }
}
