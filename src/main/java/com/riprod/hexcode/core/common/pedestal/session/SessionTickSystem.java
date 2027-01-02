package com.riprod.hexcode.core.common.pedestal.session;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

public class SessionTickSystem extends EntityTickingSystem<EntityStore> {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    @Override
    public Query<EntityStore> getQuery() {
        return HexcodeSessionComponent.getComponentType();
    }

    @Override
    public void tick(float dt, int index, ArchetypeChunk<EntityStore> chunk,
            Store<EntityStore> store, CommandBuffer<EntityStore> buffer) {
        try {
            Ref<EntityStore> ownerRef = chunk.getReferenceTo(index);
            HexcodeSessionComponent session = chunk.getComponent(index,
                    HexcodeSessionComponent.getComponentType());

            if (session.getOwnerRef() == null) {
                session.setOwnerRef(ownerRef);
            }
            applyReplacement(buffer, ownerRef, session);
        } catch (Exception e) {
            LOGGER.atSevere().withCause(e).log("[hexcode] SessionTickSystem failed");
        }
    }

    private static void applyReplacement(CommandBuffer<EntityStore> buffer, Ref<EntityStore> ownerRef,
            HexcodeSessionComponent session) {
        var replacement = session.getPendingReplacement();
        if (replacement == null) {
            return;
        }
        session.clearPendingReplacement();
        var slotKey = session.getActiveSlotKey();
        var profile = session.getProfile();
        if (slotKey == null || profile == null) {
            return;
        }
        session.setActiveSlotKey(null);
        session.setStoredItem(profile.writeHex(session.getStoredItem(), slotKey, replacement.hex()));
        session.setPendingReenterSlotKey(replacement.reopen() ? slotKey : null);
        session.notifyHexReplaced();
        SessionUtils.enterContext(buffer, ownerRef, profile.getEntryContext());
    }
}
