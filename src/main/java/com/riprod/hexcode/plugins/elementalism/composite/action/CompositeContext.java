package com.riprod.hexcode.plugins.elementalism.composite.action;

import javax.annotation.Nullable;

import org.joml.Vector3i;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.plugins.elementalism.composite.CompositeAsset;
import com.riprod.hexcode.plugins.elementalism.tier.ElementalTier;

public record CompositeContext(
        CompositeAsset composite,
        String existingStatusId,
        ElementalTier incoming,
        HexContext incomingContext,
        CommandBuffer<EntityStore> buffer,
        @Nullable Ref<EntityStore> entity,
        @Nullable Vector3i block) {
}
