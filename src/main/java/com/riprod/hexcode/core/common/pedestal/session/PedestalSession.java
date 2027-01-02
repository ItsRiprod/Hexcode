package com.riprod.hexcode.core.common.pedestal.session;

import javax.annotation.Nullable;

import org.joml.Vector3i;

import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.modules.block.BlockModule;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.obelisk.component.ObeliskBlockComponent;
import com.riprod.hexcode.core.common.pedestal.component.PedestalBlockComponent;

public record PedestalSession(HexcodeSessionComponent session, PedestalBlockComponent pedestal) {

    @Nullable
    public static PedestalSession of(Ref<EntityStore> player, ComponentAccessor<EntityStore> accessor) {
        var session = SessionUtils.resolveSessionByPlayer(player, accessor);
        return session != null ? at(session.getPedestalLocation(), accessor) : null;
    }

    @Nullable
    public static PedestalSession of(ObeliskBlockComponent obelisk, ComponentAccessor<EntityStore> accessor) {
        return at(obelisk.getRegisteredPedestalLoc(), accessor);
    }

    @Nullable
    private static PedestalSession at(@Nullable Vector3i pos, ComponentAccessor<EntityStore> accessor) {
        var pedestal = pos != null
                ? BlockModule.getComponent(PedestalBlockComponent.getComponentType(),
                        accessor.getExternalData().getWorld(), pos.x, pos.y, pos.z)
                : null;
        var session = pedestal != null ? SessionUtils.resolveSession(pedestal, accessor) : null;
        return session != null ? new PedestalSession(session, pedestal) : null;
    }
}
