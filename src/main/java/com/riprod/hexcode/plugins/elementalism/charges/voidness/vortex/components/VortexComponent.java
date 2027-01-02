package com.riprod.hexcode.plugins.elementalism.charges.voidness.vortex.components;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import it.unimi.dsi.fastutil.objects.Object2FloatOpenHashMap;
import lombok.Getter;
import lombok.Setter;

public class VortexComponent implements Component<EntityStore> {

    @Getter
    @Setter
    private static ComponentType<EntityStore, VortexComponent> componentType;

    private final Object2FloatOpenHashMap<Ref<EntityStore>> occupants = new Object2FloatOpenHashMap<>();
    private String stageId;
    @Nullable
    private Ref<EntityStore> caster;
    private float beatCooldown;
    private boolean closed;

    public VortexComponent() {
    }

    public VortexComponent(String stageId, @Nullable Ref<EntityStore> caster) {
        this.stageId = stageId;
        this.caster = caster;
    }

    public String getStageId() {
        return this.stageId;
    }

    @Nullable
    public Ref<EntityStore> getCaster() {
        return this.caster;
    }

    public Object2FloatOpenHashMap<Ref<EntityStore>> getOccupants() {
        return this.occupants;
    }

    public boolean beat(float dt, float interval) {
        this.beatCooldown -= dt;
        if (this.beatCooldown > 0f) {
            return false;
        }
        this.beatCooldown = interval;
        return true;
    }

    public boolean close() {
        if (this.closed) {
            return false;
        }
        this.closed = true;
        return true;
    }

    @Nonnull
    @Override
    public VortexComponent clone() {
        var copy = new VortexComponent(this.stageId, this.caster);
        copy.occupants.putAll(this.occupants);
        copy.beatCooldown = this.beatCooldown;
        copy.closed = this.closed;
        return copy;
    }
}
