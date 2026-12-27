package com.riprod.hexcode.api.execution;

import javax.annotation.Nonnull;

import org.joml.Vector3d;

import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.glyphs.variables.HexVar;

public class IllegalOperationException extends RuntimeException {

    public IllegalOperationException(String message) {
        super(message, null, false, false);
    }

    public static <T extends HexVar> T requireFinite(T value) {
        if (value != null && !value.isFinite()) {
            throw new IllegalOperationException("non-finite result: " + value.describe());
        }
        return value;
    }

    @Nonnull
    public static Vector3d requirePosition(@Nonnull HexVar value, @Nonnull ComponentAccessor<EntityStore> accessor) {
        var position = value.position(accessor);
        if (position == null) {
            throw new IllegalOperationException(value.typeName() + " has no position");
        }
        return position;
    }
}
