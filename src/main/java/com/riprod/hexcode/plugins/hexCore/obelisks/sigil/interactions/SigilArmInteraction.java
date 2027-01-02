package com.riprod.hexcode.plugins.hexCore.obelisks.sigil.interactions;

import javax.annotation.Nonnull;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.InteractionState;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.protocol.WaitForDataFrom;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.modules.block.BlockModule;
import com.hypixel.hytale.server.core.modules.interaction.interaction.CooldownHandler;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.SimpleInstantInteraction;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.NotificationUtil;
import com.riprod.hexcode.plugins.hexCore.obelisks.sigil.SigilDisplay;
import com.riprod.hexcode.core.common.pedestal.session.PedestalSession;
import com.riprod.hexcode.core.common.context.CasterComponent;
import com.riprod.hexcode.core.common.obelisk.component.ObeliskBlockComponent;
import com.riprod.hexcode.core.common.pedestal.session.HexcodeSessionComponent;
import com.riprod.hexcode.plugins.hexCore.contexts.crafting.component.CraftingState;
import com.riprod.hexcode.plugins.hexCore.obelisks.sigil.SigilObelisk;
import com.riprod.hexcode.plugins.hexCore.obelisks.sigil.SigilSessionState;

public class SigilArmInteraction extends SimpleInstantInteraction {
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    @Nonnull
    public static final BuilderCodec<SigilArmInteraction> CODEC = BuilderCodec
            .builder(SigilArmInteraction.class, SigilArmInteraction::new, SimpleInstantInteraction.CODEC)
            .build();

    public SigilArmInteraction() {
    }

    @Nonnull
    @Override
    public WaitForDataFrom getWaitForDataFrom() {
        return WaitForDataFrom.Server;
    }

    @Override
    protected void firstRun(@Nonnull InteractionType type, @Nonnull InteractionContext ctx,
            @Nonnull CooldownHandler cooldown) {
        try {
            var buffer = ctx.getCommandBuffer();
            var playerRef = ctx.getEntity();
            if (buffer == null || playerRef == null || !playerRef.isValid()) {
                ctx.getState().state = InteractionState.Failed;
                return;
            }

            var pr = buffer.getComponent(playerRef, PlayerRef.getComponentType());
            if (pr == null) {
                ctx.getState().state = InteractionState.Failed;
                return;
            }

            var casterComp = buffer.getComponent(playerRef,
                    CasterComponent.getComponentType());
            if (casterComp == null || !CraftingState.CONTEXT_ID.equals(casterComp.getCurrentContext())) {
                pr.sendMessage(Message.translation("hexcode.sigils.set.mustCraft"));
                ctx.getState().state = InteractionState.Failed;
                return;
            }

            var targetBlock = ctx.getTargetBlock();
            var obelisk = BlockModule.getComponent(ObeliskBlockComponent.getComponentType(),
                    buffer.getExternalData().getWorld(), targetBlock.x, targetBlock.y, targetBlock.z);
            var active = obelisk != null ? PedestalSession.of(obelisk, buffer) : null;
            if (active == null) {
                pr.sendMessage(Message.translation("hexcode.sigils.set.notLinked"));
                ctx.getState().state = InteractionState.Failed;
                return;
            }
            var session = active.session();
            if (!session.isOwner(playerRef)) {
                pr.sendMessage(Message.translation("hexcode.sigils.set.notOwner"));
                ctx.getState().state = InteractionState.Failed;
                return;
            }

            var state = session.state(SigilObelisk.HANDLER_ID, SigilSessionState::new);
            if (state.isCaptureArmed()) {
                state.setCaptureArmed(false);
                clearSigil(buffer, session, state, pr);
                return;
            }
            state.setCaptureArmed(true);
            notify(pr, "hexcode.sigils.set.armed", "hexcode.sigils.set.armedDesc");
        } catch (Exception e) {
            LOGGER.atSevere().withCause(e).log("SigilArmInteraction failed");
            ctx.getState().state = InteractionState.Failed;
        }
    }

    private static void clearSigil(CommandBuffer<EntityStore> buffer, HexcodeSessionComponent session,
            SigilSessionState state, PlayerRef player) {
        var hex = session.getActiveHex(buffer);
        if (hex == null || !hex.hasSigil()) {
            notify(player, "hexcode.sigils.set.cancelled", "hexcode.sigils.set.cancelledDesc");
            return;
        }
        hex.setSigil(null);
        SigilDisplay.despawn(buffer, state);
        notify(player, "hexcode.sigils.set.removed", "hexcode.sigils.set.removedDesc");
    }

    private static void notify(PlayerRef player, String title, String description) {
        NotificationUtil.sendNotification(player.getPacketHandler(), Message.translation(title),
                Message.translation(description));
    }
}
