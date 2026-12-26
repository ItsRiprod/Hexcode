package com.riprod.hexcode.plugins.elementalism.glyphs.fortify.components;

import javax.annotation.Nonnull;

import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import lombok.Getter;
import lombok.Setter;

public class FortifyWardComponent implements Component<EntityStore> {

    @Getter
    @Setter
    private static ComponentType<EntityStore, FortifyWardComponent> componentType;

    @Nonnull
    @Override
    public FortifyWardComponent clone() {
        return new FortifyWardComponent();
    }
}
