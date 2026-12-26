package com.riprod.hexcode.core.common.execution.interactions;

import javax.annotation.Nonnull;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.InteractionState;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.protocol.WaitForDataFrom;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.modules.interaction.interaction.CooldownHandler;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.SimpleInstantInteraction;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.execution.component.CasterStateComponent;
import com.riprod.hexcode.core.common.execution.resource.HexCastStore;

public class HexDispel extends SimpleInstantInteraction {
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    @Nonnull
    public static final BuilderCodec<HexDispel> CODEC = BuilderCodec
            .builder(HexDispel.class, HexDispel::new, SimpleInstantInteraction.CODEC)
            .build();

    public HexDispel() {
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
            Ref<EntityStore> player = ctx.getEntity();
            if (buffer == null || player == null || !player.isValid()) {
                ctx.getState().state = InteractionState.Failed;
                return;
            }

            CasterStateComponent casterState = buffer.getComponent(player,
                    CasterStateComponent.getComponentType());
            HexCastStore casts = buffer.getResource(HexCastStore.getResourceType());
            int count = casterState != null ? casterState.cancelAll(casts, buffer) : 0;
            if (count == 0) {
                ctx.getState().state = InteractionState.Failed;
                return;
            }
            PlayerRef pr = buffer.getComponent(player, PlayerRef.getComponentType());
            if (pr != null) {
                pr.sendMessage(Message.raw("dispelled " + count + " active spell(s)"));
            }
        } catch (Exception e) {
            LOGGER.atSevere().withCause(e).log("HexDispel failed");
            ctx.getState().state = InteractionState.Failed;
        }
    }

    @Override
    protected void simulateFirstRun(@Nonnull InteractionType type, @Nonnull InteractionContext ctx,
            @Nonnull CooldownHandler cooldown) {
    }
}
