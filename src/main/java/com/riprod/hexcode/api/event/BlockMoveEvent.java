package com.riprod.hexcode.api.event;

import javax.annotation.Nonnull;

import org.joml.Vector3i;

import com.hypixel.hytale.component.system.CancellableEcsEvent;

public class BlockMoveEvent extends CancellableEcsEvent {

    private final Vector3i block;

    public BlockMoveEvent(@Nonnull Vector3i block) {
        this.block = new Vector3i(block);
    }

    @Nonnull
    public Vector3i getBlock() {
        return block;
    }
}
