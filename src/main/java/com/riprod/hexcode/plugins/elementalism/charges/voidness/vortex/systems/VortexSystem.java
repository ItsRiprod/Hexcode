package com.riprod.hexcode.plugins.elementalism.charges.voidness.vortex.systems;

import java.time.Duration;

import javax.annotation.Nonnull;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.DelayedEntitySystem;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.modules.entity.DespawnComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.physics.systems.IVelocityModifyingSystem;
import com.hypixel.hytale.server.core.modules.time.TimeResource;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.plugins.elementalism.charges.voidness.vortex.VortexStage;
import com.riprod.hexcode.plugins.elementalism.charges.voidness.vortex.components.VortexComponent;
import com.riprod.hexcode.plugins.elementalism.components.assets.ElementStageIndex;
import com.riprod.hexcode.utils.LogScopes;

public class VortexSystem extends DelayedEntitySystem<EntityStore> implements IVelocityModifyingSystem {
    private static final HytaleLogger LOGGER = HytaleLogger.get(LogScopes.ELEMENT);
    private static final float PULSE_SECONDS = 0.25f;

    private final Query<EntityStore> query = Query.and(VortexComponent.getComponentType(),
            TransformComponent.getComponentType(), DespawnComponent.getComponentType());

    public VortexSystem() {
        super(PULSE_SECONDS);
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        return this.query;
    }

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
            @Nonnull CommandBuffer<EntityStore> buffer) {
        var vortex = chunk.getComponent(index, VortexComponent.getComponentType());
        if (!(ElementStageIndex.getStage(vortex.getStageId()) instanceof VortexStage stage)) {
            LOGGER.atWarning().log("Vortex stage '%s' is no longer loaded, closing its field", vortex.getStageId());
            buffer.tryRemoveEntity(chunk.getReferenceTo(index), RemoveReason.REMOVE);
            return;
        }
        var center = chunk.getComponent(index, TransformComponent.getComponentType()).getPosition();
        var closesAt = chunk.getComponent(index, DespawnComponent.getComponentType()).getDespawn();
        var now = store.getResource(TimeResource.getResourceType()).getNow();
        var remaining = closesAt != null ? Duration.between(now, closesAt).toMillis() / 1000f : 0f;
        stage.pulse(vortex, center, dt, remaining, remaining <= getIntervalSec(), buffer);
    }
}
