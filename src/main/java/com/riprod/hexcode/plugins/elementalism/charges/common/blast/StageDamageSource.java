package com.riprod.hexcode.plugins.elementalism.charges.common.blast;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.plugins.elementalism.charges.ElementalStage;

public interface StageDamageSource extends Damage.Source {
    ElementalStage stage();

    @Nullable
    Ref<EntityStore> caster();

    List<Struck> struck();

    static StageDamageSource of(ElementalStage stage, HexContext ctx) {
        var caster = ctx.getRootRef();
        return caster.isValid() ? new Attributed(caster, stage) : new Unattributed(stage, new ArrayList<>());
    }

    record Struck(Ref<EntityStore> ref, float strength) {
    }

    final class Attributed extends Damage.EntitySource implements StageDamageSource {
        private final ElementalStage stage;
        private final List<Struck> struck = new ArrayList<>();

        private Attributed(Ref<EntityStore> caster, ElementalStage stage) {
            super(caster);
            this.stage = stage;
        }

        @Override
        public ElementalStage stage() {
            return this.stage;
        }

        @Override
        public Ref<EntityStore> caster() {
            return this.sourceRef;
        }

        @Override
        public List<Struck> struck() {
            return this.struck;
        }
    }

    record Unattributed(ElementalStage stage, List<Struck> struck) implements StageDamageSource {
        @Nullable
        @Override
        public Ref<EntityStore> caster() {
            return null;
        }
    }
}
