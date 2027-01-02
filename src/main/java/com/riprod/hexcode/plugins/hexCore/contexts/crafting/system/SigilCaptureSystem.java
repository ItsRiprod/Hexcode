package com.riprod.hexcode.plugins.hexCore.contexts.crafting.system;

import java.util.ArrayList;
import java.util.Set;

import javax.annotation.Nonnull;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.Order;
import com.hypixel.hytale.component.dependency.SystemDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.NotificationUtil;
import com.riprod.hexcode.core.common.pedestal.session.PedestalSession;
import com.riprod.hexcode.api.dispatch.ShapeDrawnEvent;
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.core.common.hexes.component.SigilStroke;
import com.riprod.hexcode.plugins.hexCore.contexts.crafting.component.CraftingState;
import com.riprod.hexcode.plugins.hexCore.obelisks.sigil.SigilDisplay;
import com.riprod.hexcode.plugins.hexCore.obelisks.sigil.SigilObelisk;
import com.riprod.hexcode.plugins.hexCore.obelisks.sigil.SigilSessionState;

public class SigilCaptureSystem extends EntityEventSystem<EntityStore, ShapeDrawnEvent> {

    public SigilCaptureSystem() {
        super(ShapeDrawnEvent.class);
    }

    @Override
    public Query<EntityStore> getQuery() {
        return CraftingState.getComponentType();
    }

    @Nonnull
    @Override
    public Set<Dependency<EntityStore>> getDependencies() {
        return Set.of(new SystemDependency<>(Order.BEFORE, CraftingShapeDrawnSystem.class));
    }

    @Override
    public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> chunk,
            @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> buffer,
            @Nonnull ShapeDrawnEvent event) {
        var player = chunk.getReferenceTo(index);
        var active = PedestalSession.of(player, buffer);
        if (active == null || !active.session().isOwner(player)) {
            return;
        }
        var session = active.session();
        if (!(session.peekState(SigilObelisk.HANDLER_ID)
                instanceof SigilSessionState state) || !state.isCaptureArmed()) {
            return;
        }

        event.setCancelled(true);
        var drawn = event.getStructure().getShapes();
        var pr = buffer.getComponent(player, PlayerRef.getComponentType());

        var hex = session.getActiveHex(buffer);
        if (hex == null) {
            return;
        }

        var strokes = new ArrayList<SigilStroke>(drawn.size());
        for (var shape : drawn) {
            strokes.add(new SigilStroke(shape.getShapeId(), shape.getRelativeSize()));
        }
        hex.setSigil(strokes);
        state.setCaptureArmed(false);

        var obeliskPos = SigilObelisk.boundPosition(active.pedestal(), buffer);
        if (obeliskPos != null) {
            SigilDisplay.refresh(buffer, state, obeliskPos, strokes);
        }
        SigilObelisk.playFeedback(EffectSlot.Start, obeliskPos, buffer);
        if (pr != null) {
            NotificationUtil.sendNotification(pr.getPacketHandler(),
                    Message.translation("hexcode.sigils.set.done"),
                    Message.translation("hexcode.sigils.set.doneDesc"));
        }
    }
}
