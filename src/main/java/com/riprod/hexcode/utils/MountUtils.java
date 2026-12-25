package com.riprod.hexcode.utils;

import com.hypixel.hytale.builtin.mounts.MountedComponent;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.protocol.MovementControllerType;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import java.util.concurrent.atomic.AtomicInteger;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class MountUtils {
    private static final int FIRST_SEAT = MountedComponent.DRIVER_SEAT_INDEX + 1;
    private static final AtomicInteger NEXT_SEAT = new AtomicInteger(FIRST_SEAT);

    private MountUtils() {
    }

    public static MountedComponent attach(Ref<EntityStore> parent, Vector3f offset) {
        return MountedComponent.forEntity(parent, nextSeat(), null, offset, MovementControllerType.Passenger);
    }

    public static Vector3d worldPosition(TransformComponent parent, Vector3fc offset) {
        return parent.getRotation().transform(new Vector3d(offset)).add(parent.getPosition());
    }

    private static int nextSeat() {
        return NEXT_SEAT.getAndUpdate(seat -> seat == Integer.MAX_VALUE ? FIRST_SEAT : seat + 1);
    }
}
