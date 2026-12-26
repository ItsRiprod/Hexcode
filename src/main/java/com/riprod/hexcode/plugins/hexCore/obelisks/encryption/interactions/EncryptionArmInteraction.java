package com.riprod.hexcode.plugins.hexCore.obelisks.encryption.interactions;

import javax.annotation.Nonnull;

import org.joml.Vector3i;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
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
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.NotificationUtil;
import com.riprod.hexcode.core.common.context.CasterComponent;
import com.riprod.hexcode.core.common.imbuement.asset.ImbuementProfileAsset;
import com.riprod.hexcode.core.common.obelisk.component.ObeliskBlockComponent;
import com.riprod.hexcode.core.common.pedestal.component.PedestalBlockComponent;
import com.riprod.hexcode.core.common.pedestal.session.HexcodeSessionComponent;
import com.riprod.hexcode.core.common.pedestal.session.SessionUtils;
import com.riprod.hexcode.plugins.hexCore.contexts.crafting.component.CraftingState;
import com.riprod.hexcode.plugins.hexCore.obelisks.encryption.EncryptionObelisk;
import com.riprod.hexcode.plugins.hexCore.obelisks.encryption.EncryptionSessionState;

public class EncryptionArmInteraction extends SimpleInstantInteraction {
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    @Nonnull
    public static final BuilderCodec<EncryptionArmInteraction> CODEC = BuilderCodec
            .builder(EncryptionArmInteraction.class, EncryptionArmInteraction::new, SimpleInstantInteraction.CODEC)
            .build();

    public EncryptionArmInteraction() {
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
            CommandBuffer<EntityStore> buffer = ctx.getCommandBuffer();
            Ref<EntityStore> playerRef = ctx.getEntity();
            if (buffer == null || playerRef == null || !playerRef.isValid()) {
                ctx.getState().state = InteractionState.Failed;
                return;
            }

            PlayerRef pr = buffer.getComponent(playerRef, PlayerRef.getComponentType());
            if (pr == null) {
                ctx.getState().state = InteractionState.Failed;
                return;
            }

            CasterComponent casterComp = buffer.getComponent(playerRef,
                    CasterComponent.getComponentType());
            if (casterComp == null || !CraftingState.CONTEXT_ID.equals(casterComp.getCurrentContext())) {
                pr.sendMessage(Message.translation("hexcode.components.encode.mustCraft"));
                ctx.getState().state = InteractionState.Failed;
                return;
            }

            var targetBlock = ctx.getTargetBlock();
            World world = buffer.getExternalData().getWorld();
            ObeliskBlockComponent obelisk = BlockModule.getComponent(
                    ObeliskBlockComponent.getComponentType(), world,
                    targetBlock.x, targetBlock.y, targetBlock.z);
            Vector3i pedestalLoc = obelisk != null ? obelisk.getRegisteredPedestalLoc() : null;
            PedestalBlockComponent pedestal = pedestalLoc != null
                    ? BlockModule.getComponent(PedestalBlockComponent.getComponentType(), world,
                            pedestalLoc.x, pedestalLoc.y, pedestalLoc.z)
                    : null;
            HexcodeSessionComponent session = pedestal != null
                    ? SessionUtils.resolveSession(pedestal, buffer)
                    : null;
            ImbuementProfileAsset profile = session != null ? session.getProfile() : null;
            if (session == null || profile == null
                    || !profile.allowsObelisk(EncryptionObelisk.HANDLER_ID)) {
                pr.sendMessage(Message.translation("hexcode.components.encode.notComponent"));
                ctx.getState().state = InteractionState.Failed;
                return;
            }
            if (!session.isOwner(playerRef)) {
                pr.sendMessage(Message.translation("hexcode.components.encode.notOwner"));
                ctx.getState().state = InteractionState.Failed;
                return;
            }

            EncryptionSessionState state = session.obeliskState(EncryptionObelisk.HANDLER_ID,
                    EncryptionSessionState::new);
            state.setCaptureArmed(true);
            NotificationUtil.sendNotification(pr.getPacketHandler(),
                    Message.translation("hexcode.components.encode.armed"),
                    Message.translation("hexcode.components.encode.armedDesc"));
        } catch (Exception e) {
            LOGGER.atSevere().withCause(e).log("EncryptionArmInteraction failed");
            ctx.getState().state = InteractionState.Failed;
        }
    }
}
