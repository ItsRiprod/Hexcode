package com.riprod.hexcode.plugins.elementalism.glyphs.fortify.systems;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.SystemGroup;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageEventSystem;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageModule;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.construct.state.ConstructStateUtil;
import com.riprod.hexcode.core.common.glyphs.variables.EntityVar;
import com.riprod.hexcode.core.common.protection.HexProtection;
import com.riprod.hexcode.plugins.elementalism.glyphs.fortify.FortifyGlyph;
import com.riprod.hexcode.plugins.elementalism.glyphs.fortify.FortifyState;
import com.riprod.hexcode.plugins.elementalism.glyphs.fortify.components.FortifyWardComponent;

public class FortifyWardDamageSystem extends DamageEventSystem {

    @Override
    public Query<EntityStore> getQuery() {
        return FortifyWardComponent.getComponentType();
    }

    @Nullable
    @Override
    public SystemGroup<EntityStore> getGroup() {
        return DamageModule.get().getFilterDamageGroup();
    }

    @Override
    public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
            @Nonnull CommandBuffer<EntityStore> buffer, @Nonnull Damage damage) {
        var probeCause = DamageCause.getAssetMap().getIndex(HexProtection.PROBE_CAUSE_ID);
        if (damage.isCancelled() || damage.getDamageCauseIndex() == probeCause) {
            return;
        }
        var state = ConstructStateUtil.findState(buffer, chunk.getReferenceTo(index), FortifyGlyph.TYPE,
                FortifyState.class);
        if (state == null || state.isConsumed()) {
            return;
        }
        state.consume(attackerOf(damage, buffer));
        damage.setCancelled(true);
    }

    @Nullable
    private static EntityVar attackerOf(Damage damage, CommandBuffer<EntityStore> buffer) {
        if (!(damage.getSource() instanceof Damage.EntitySource source)) {
            return null;
        }
        var attacker = source.getRef();
        if (attacker == null || !attacker.isValid()) {
            return null;
        }
        if (source instanceof Damage.ProjectileSource projectile && attacker.equals(projectile.getProjectile())) {
            return null;
        }
        var uuid = buffer.getComponent(attacker, UUIDComponent.getComponentType());
        return uuid != null ? new EntityVar(uuid.getUuid(), attacker) : null;
    }
}
