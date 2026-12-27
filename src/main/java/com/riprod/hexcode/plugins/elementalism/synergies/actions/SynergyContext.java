package com.riprod.hexcode.plugins.elementalism.synergies.actions;

import java.util.List;

import javax.annotation.Nullable;

import org.joml.Vector3i;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.plugins.elementalism.charges.ElementalStage;
import com.riprod.hexcode.plugins.elementalism.synergies.SynergyAsset;
import com.riprod.hexcode.plugins.elementalism.synergies.SynergyOutcome;

public record SynergyContext(
        SynergyAsset synergy,
        List<String> existing,
        ElementalStage incoming,
        @Nullable Ref<EntityStore> caster,
        float strength,
        CommandBuffer<EntityStore> buffer,
        @Nullable Ref<EntityStore> entity,
        @Nullable Vector3i block) {

    @Nullable
    public SynergyOutcome outcome() {
        return this.entity != null ? this.synergy.getEntity() : this.synergy.getBlock();
    }

    public SynergyContext withStrength(float strength) {
        return new SynergyContext(this.synergy, this.existing, this.incoming, this.caster, strength, this.buffer,
                this.entity, this.block);
    }
}
