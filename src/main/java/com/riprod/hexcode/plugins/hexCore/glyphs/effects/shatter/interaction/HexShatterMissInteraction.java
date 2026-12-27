package com.riprod.hexcode.plugins.hexCore.glyphs.effects.shatter.interaction;

import javax.annotation.Nonnull;

import org.joml.Vector3d;
import org.joml.Vector3i;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.BlockPosition;
import com.hypixel.hytale.protocol.InteractionState;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.protocol.WaitForDataFrom;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.modules.interaction.interaction.CooldownHandler;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.Interaction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.SimpleInteraction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.data.Collector;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.core.common.construct.system.HexConstructSpawner;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.variables.BlockVar;
import com.riprod.hexcode.core.common.glyphs.variables.PositionVar;
import com.riprod.hexcode.plugins.hexCore.glyphs.effects.shatter.ShatterGlyph;
import com.riprod.hexcode.plugins.hexCore.glyphs.selectors.projectile.component.ProjectileState;

public class HexShatterMissInteraction extends SimpleInteraction {
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    @Nonnull
    public static final BuilderCodec<HexShatterMissInteraction> CODEC = BuilderCodec
            .builder(HexShatterMissInteraction.class, HexShatterMissInteraction::new, SimpleInteraction.CODEC)
            .build();

    public HexShatterMissInteraction() {
    }

    @Override
    protected void tick0(boolean firstRun, float time, @Nonnull InteractionType type,
            @Nonnull InteractionContext ctx, @Nonnull CooldownHandler cooldown) {
        ProjectileState consumed = null;
        try {
            if (!firstRun) {
                ctx.getState().state = InteractionState.Finished;
                return;
            }

            CommandBuffer<EntityStore> buffer = ctx.getCommandBuffer();
            Ref<EntityStore> shardRef = ctx.getEntity();
            if (buffer == null || shardRef == null || !shardRef.isValid()) {
                ctx.getState().state = InteractionState.Failed;
                return;
            }

            var state = buffer.getComponent(shardRef, ProjectileState.getComponentType());
            if (state == null || state.getHexContext() == null
                    || HexConstructSpawner.detachExisting(buffer, shardRef, ShatterGlyph.TYPE).isEmpty()) {
                ctx.getState().state = InteractionState.Finished;
                return;
            }
            consumed = state;

            BlockPosition rawHitBlock = ctx.getMetaStore().getMetaObject(Interaction.TARGET_BLOCK_RAW);

            var hitBlock = rawHitBlock != null
                    ? new Vector3i(rawHitBlock.x, rawHitBlock.y, rawHitBlock.z)
                    : null;

            // raw hit location
            var hitLocation = ctx.getMetaStore()
                    .getMetaObject(Interaction.HIT_LOCATION);

            var hitPos = hitLocation != null
                    ? new Vector3d(hitLocation.x, hitLocation.y, hitLocation.z)
                    : null;

            var hexContext = state.getHexContext();
            
            hexContext.updateRuntimeAccessors(buffer);

            var triggering = state.getTriggeringGlyph();
            if (hitPos != null) {
                if (triggering != null) {
                    triggering.writeOutput(
                            hitBlock != null
                                    ? new BlockVar(hitBlock)
                                    : new PositionVar(hitPos),
                            hexContext);
                }

                ShatterGlyph.renderShardHit(GlyphAsset.of(triggering, ShatterGlyph.class), hitPos, hexContext, buffer);
            }

            consumed = null;
            HexExecuter.continueExecution(state.getNextLinks(), hexContext);

            buffer.tryRemoveEntity(shardRef, RemoveReason.REMOVE);

            ctx.getState().state = InteractionState.Finished;
        } catch (Exception e) {
            LOGGER.atSevere().withCause(e).log("[hexcode] HexShatterMissInteraction failed: %s", e.getMessage());
            abandon(consumed, ctx);
            ctx.getState().state = InteractionState.Failed;
        }
    }

    private static void abandon(ProjectileState consumed, InteractionContext ctx) {
        if (consumed == null) return;
        var buffer = ctx.getCommandBuffer();
        var hexContext = consumed.getHexContext();
        if (hexContext != null) {
            hexContext.updateRuntimeAccessors(buffer);
            HexExecuter.endBranch(hexContext);
        }
        var shardRef = ctx.getEntity();
        if (buffer != null && shardRef != null && shardRef.isValid()) {
            buffer.tryRemoveEntity(shardRef, RemoveReason.REMOVE);
        }
    }

    @Override
    protected void simulateTick0(boolean firstRun, float time, @Nonnull InteractionType type,
            @Nonnull InteractionContext ctx, @Nonnull CooldownHandler cooldown) {
    }

    @Nonnull
    @Override
    public WaitForDataFrom getWaitForDataFrom() {
        return WaitForDataFrom.Server;
    }

    @Override
    public boolean walk(@Nonnull Collector collector, @Nonnull InteractionContext ctx) {
        return false;
    }
}
