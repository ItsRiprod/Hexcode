package com.riprod.hexcode.plugins.hexCore.obelisks.seeker.interactions;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import org.joml.Vector3i;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.InteractionState;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.protocol.WaitForDataFrom;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.soundevent.config.SoundEvent;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.interaction.interaction.CooldownHandler;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.SimpleInstantInteraction;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.context.CasterComponent;
import com.riprod.hexcode.plugins.hexCore.contexts.crafting.component.CraftingState;
import com.riprod.hexcode.plugins.hexCore.obelisks.seeker.HexNamePage;

public class HexNameInteraction extends SimpleInstantInteraction {
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    @Nonnull
    public static final BuilderCodec<HexNameInteraction> CODEC = BuilderCodec
            .builder(HexNameInteraction.class, HexNameInteraction::new, SimpleInstantInteraction.CODEC)
            .appendInherited(new KeyedCodec<>("CloseSoundEventId", Codec.STRING),
                    (i, v) -> i.closeSoundEventId = v,
                    i -> i.closeSoundEventId,
                    (i, p) -> i.closeSoundEventId = p.closeSoundEventId)
            .addValidator(SoundEvent.VALIDATOR_CACHE.getValidator())
            .documentation("Sound event played at the obelisk when the naming page closes")
            .add()
            .build();

    @Nullable
    private String closeSoundEventId;

    public HexNameInteraction() {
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
            if (buffer == null) {
                ctx.getState().state = InteractionState.Failed;
                return;
            }
            Ref<EntityStore> playerRef = ctx.getEntity();
            if (playerRef == null || !playerRef.isValid()) {
                ctx.getState().state = InteractionState.Failed;
                return;
            }

            var targetBlock = ctx.getTargetBlock();
            var targetBlockLocation = new Vector3i(targetBlock.x, targetBlock.y, targetBlock.z);

            CasterComponent casterComp = buffer.getComponent(playerRef,
                    CasterComponent.getComponentType());

            PlayerRef ref = buffer.getComponent(playerRef, PlayerRef.getComponentType());
            if (ref == null) {
                ctx.getState().state = InteractionState.Failed;
                return;
            }
            if (casterComp == null || !CraftingState.CONTEXT_ID.equals(casterComp.getCurrentContext())) {
                ref.sendMessage(Message.raw("You must be in Crafting Mode to name a hex"));
                ctx.getState().state = InteractionState.Failed;
                return;
            }

            Player player = buffer.getComponent(playerRef, Player.getComponentType());
            if (player == null) {
                ctx.getState().state = InteractionState.Failed;
                return;
            }

            Store<EntityStore> store = buffer.getExternalData().getWorld().getEntityStore().getStore();
            player.getPageManager().openCustomPage(playerRef, store,
                    new HexNamePage(ref, targetBlockLocation, closeSoundEventId));
        } catch (Exception e) {
            LOGGER.atSevere().withCause(e).log("HexNameInteraction failed");
            ctx.getState().state = InteractionState.Failed;
        }
    }
}
