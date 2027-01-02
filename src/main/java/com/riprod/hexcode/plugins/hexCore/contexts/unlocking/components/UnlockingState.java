package com.riprod.hexcode.plugins.hexCore.contexts.unlocking.components;

import javax.annotation.Nonnull;

import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import lombok.Getter;
import lombok.Setter;

public class UnlockingState implements Component<EntityStore> {

    public static final String CONTEXT_ID = "unlocking";
    public static final int PRIORITY = 5;

    @Getter
    @Setter
    private static ComponentType<EntityStore, UnlockingState> componentType;

    public UnlockingState() {
    }

    @Nonnull
    @Override
    public UnlockingState clone() {
        return new UnlockingState();
    }
}
