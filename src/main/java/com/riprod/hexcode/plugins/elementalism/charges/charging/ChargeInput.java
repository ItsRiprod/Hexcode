package com.riprod.hexcode.plugins.elementalism.charges.charging;

import javax.annotation.Nonnull;

import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

public record ChargeInput(float elapsed, int branches, @Nonnull Ref<EntityStore> host,
        @Nonnull ComponentAccessor<EntityStore> accessor) {
}
