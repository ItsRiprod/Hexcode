package com.riprod.hexcode.plugins.hexCore.obelisks.sigil;

import java.util.List;

import javax.annotation.Nullable;

import org.joml.Vector3i;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.modules.block.BlockModule;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.plugins.hexCore.contexts.unlocking.components.UnlockingState;
import com.riprod.hexcode.core.common.pedestal.session.PedestalSession;
import com.riprod.hexcode.config.HexcodeConfig;
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.hexes.component.SigilStroke;
import com.riprod.hexcode.core.common.obelisk.component.ObeliskBlockComponent;
import com.riprod.hexcode.core.common.pedestal.utils.PedestalBlockUtil;
import com.riprod.hexcode.core.common.obelisk.interfaces.ObeliskInterface;
import com.riprod.hexcode.core.common.pedestal.component.PedestalBlockComponent;
import com.riprod.hexcode.core.common.pedestal.constants.PedestalState;
import com.riprod.hexcode.core.common.pedestal.session.HexcodeSessionComponent;

public class SigilObelisk implements ObeliskInterface {

    public static final String HANDLER_ID = ObeliskBlockComponent.SIGIL_HANDLER_ID;

    public static final String LOCKED_BLOCK_STATE = "Encryption";

    @Override
    public void onStateChange(CommandBuffer<EntityStore> buffer, ObeliskBlockComponent obelisk,
            Vector3i obeliskPos, PedestalState previousState, PedestalState newState) {
        var active = PedestalSession.of(obelisk, buffer);
        if (active == null) return;
        var session = active.session();
        var state = session.state(HANDLER_ID, SigilSessionState::new);
        if (newState == PedestalState.CRAFTING) {
            SigilDisplay.refresh(buffer, state, obeliskPos, storedSigil(buffer, session));
        } else {
            SigilDisplay.despawn(buffer, state);
        }
        if (newState == PedestalState.SELECTING && sessionLocked(buffer, session)) {
            PedestalBlockUtil.changeBlockState(buffer.getExternalData().getWorld(), obeliskPos,
                    LOCKED_BLOCK_STATE);
        }
    }

    @Nullable
    public static String soleSlotKey(HexcodeSessionComponent session) {
        var profile = session.getProfile();
        if (profile == null) return null;
        var slots = profile.resolveSlots(session.getStoredItem());
        return slots.isEmpty() ? null : slots.keySet().iterator().next();
    }

    public static boolean sessionLocked(CommandBuffer<EntityStore> buffer,
            HexcodeSessionComponent session) {
        var profile = session.getProfile();
        var slotKey = soleSlotKey(session);
        if (slotKey == null || !UnlockingState.CONTEXT_ID.equals(profile.getEntryContext())) return false;
        if (session.peekState(HANDLER_ID) instanceof SigilSessionState state
                && state.isUnlocked()) {
            return false;
        }
        var stored = session.getHexAt(slotKey, buffer);
        return stored != null && stored.hasSigil();
    }

    @Override
    public void onExitCrafting(CommandBuffer<EntityStore> buffer, Ref<EntityStore> playerRef,
            ObeliskBlockComponent obelisk) {
        var active = PedestalSession.of(obelisk, buffer);
        if (active != null && active.session().peekState(HANDLER_ID) instanceof SigilSessionState state) {
            state.setCaptureArmed(false);
            SigilDisplay.despawn(buffer, state);
        }
    }

    @Nullable
    public static Vector3i boundPosition(PedestalBlockComponent pedestal,
            CommandBuffer<EntityStore> buffer) {
        var world = buffer.getExternalData().getWorld();
        for (var pos : pedestal.getActiveObelisks()) {
            if (pos == null) continue;
            var obelisk = BlockModule.getComponent(
                    ObeliskBlockComponent.getComponentType(), world, pos.x, pos.y, pos.z);
            if (obelisk != null && HANDLER_ID.equals(obelisk.getHandlerId())) {
                return pos;
            }
        }
        return null;
    }

    public static void playFeedback(EffectSlot slot, @Nullable Vector3i obeliskPos,
            CommandBuffer<EntityStore> buffer) {
        var center = obeliskPos != null ? EffectsUtils.blockCenter(obeliskPos) : null;
        EffectsUtils.render(slot, HexcodeConfig.get().getSigilEffects(), center, buffer);
    }

    public static boolean bound(PedestalBlockComponent pedestal, CommandBuffer<EntityStore> buffer) {
        return boundPosition(pedestal, buffer) != null;
    }

    @Nullable
    private static List<SigilStroke> storedSigil(CommandBuffer<EntityStore> buffer,
            HexcodeSessionComponent session) {
        var hex = session.getHexAt(session.getActiveSlotKey(), buffer);
        return hex != null ? hex.getSigil() : null;
    }
}
