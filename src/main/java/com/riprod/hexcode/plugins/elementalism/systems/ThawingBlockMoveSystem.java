package com.riprod.hexcode.plugins.elementalism.systems;

import javax.annotation.Nonnull;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.system.WorldEventSystem;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.api.event.BlockMoveEvent;
import com.riprod.hexcode.plugins.elementalism.utils.StatusUtils;

public class ThawingBlockMoveSystem extends WorldEventSystem<EntityStore, BlockMoveEvent> {

    public ThawingBlockMoveSystem() {
        super(BlockMoveEvent.class);
    }

    @Override
    public void handle(@Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> buffer,
            @Nonnull BlockMoveEvent event) {
        if (StatusUtils.thaws(store.getExternalData().getWorld(), event.getBlock())) {
            event.setCancelled(true);
        }
    }
}
