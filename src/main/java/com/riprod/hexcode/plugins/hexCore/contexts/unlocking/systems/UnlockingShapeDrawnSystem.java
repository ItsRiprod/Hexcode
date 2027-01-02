package com.riprod.hexcode.plugins.hexCore.contexts.unlocking.systems;

import javax.annotation.Nonnull;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.NotificationUtil;
import com.riprod.hexcode.core.common.pedestal.session.PedestalSession;
import com.riprod.hexcode.api.dispatch.ShapeDrawnEvent;
import com.riprod.hexcode.core.common.drawing.system.GlyphCreationManager;
import com.riprod.hexcode.core.common.drawing.utils.DraftFeedback;
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.plugins.hexCore.contexts.unlocking.components.UnlockingState;
import com.riprod.hexcode.plugins.hexCore.obelisks.sigil.SigilObelisk;
import com.riprod.hexcode.plugins.hexCore.obelisks.sigil.SigilSessionState;

public class UnlockingShapeDrawnSystem extends EntityEventSystem<EntityStore, ShapeDrawnEvent> {

    public UnlockingShapeDrawnSystem() {
        super(ShapeDrawnEvent.class);
    }

    @Override
    public Query<EntityStore> getQuery() {
        return UnlockingState.getComponentType();
    }

    @Override
    public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> chunk,
            @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> buffer,
            @Nonnull ShapeDrawnEvent event) {
        event.setCancelled(true);

        var player = chunk.getReferenceTo(index);
        var active = PedestalSession.of(player, buffer);
        if (active == null) {
            return;
        }
        var session = active.session();
        var slotKey = SigilObelisk.soleSlotKey(session);
        if (slotKey == null) {
            return;
        }
        var stored = session.getHexAt(slotKey, buffer);
        if (stored == null || !stored.hasSigil()) {
            return;
        }

        var state = session.state(SigilObelisk.HANDLER_ID,
                SigilSessionState::new);
        var pr = buffer.getComponent(player, PlayerRef.getComponentType());
        var score = GlyphCreationManager.scoreSequence(event.getStructure().getShapes(), stored.getSigil());
        if (score >= GlyphCreationManager.MATCH_THRESHOLD) {
            state.setUnlocked(true);
            SigilObelisk.playFeedback(EffectSlot.End, SigilObelisk.boundPosition(active.pedestal(), buffer), buffer);
            if (pr != null) {
                NotificationUtil.sendNotification(pr.getPacketHandler(),
                        Message.translation("hexcode.sigils.unlocked.title"),
                        Message.translation("hexcode.sigils.unlocked.description"));
            }
        } else {
            DraftFeedback.playFailFeedback(buffer, player);
            if (pr != null) {
                NotificationUtil.sendNotification(pr.getPacketHandler(),
                        Message.translation("hexcode.sigils.locked.title"),
                        Message.translation("hexcode.sigils.locked.wrong"));
            }
        }
    }
}
