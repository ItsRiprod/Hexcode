package com.riprod.hexcode.plugins.hexCore.glyphs.effects.shatter.interaction;

import javax.annotation.Nonnull;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.logger.HytaleLogger;
import org.joml.Vector3d;
import com.hypixel.hytale.protocol.InteractionState;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.protocol.WaitForDataFrom;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.modules.interaction.interaction.CooldownHandler;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.Interaction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.SimpleInteraction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.data.Collector;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.plugins.hexCore.glyphs.effects.shatter.ShatterGlyph;
import com.riprod.hexcode.plugins.hexCore.glyphs.selectors.projectile.component.ProjectileState;

public class HexShatterBounceInteraction extends SimpleInteraction {
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    @Nonnull
    public static final BuilderCodec<HexShatterBounceInteraction> CODEC = BuilderCodec
            .builder(HexShatterBounceInteraction.class, HexShatterBounceInteraction::new, SimpleInteraction.CODEC)
            .build();

    public HexShatterBounceInteraction() {
    }

    @Override
    protected void tick0(boolean firstRun, float time, @Nonnull InteractionType type,
            @Nonnull InteractionContext ctx, @Nonnull CooldownHandler cooldown) {
        try {
            if (!firstRun) {
                ctx.getState().state = InteractionState.Finished;
                return;
            }

            var buffer = ctx.getCommandBuffer();
            var shardRef = ctx.getEntity();
            if (buffer == null || shardRef == null || !shardRef.isValid()) {
                ctx.getState().state = InteractionState.Finished;
                return;
            }

            var state = buffer.getComponent(shardRef, ProjectileState.getComponentType());
            var hexContext = state != null ? state.getHexContext() : null;

            var hitLocation = ctx.getMetaStore().getMetaObject(Interaction.HIT_LOCATION);
            if (hitLocation != null && hexContext != null && state != null) {
                var hitPos = new Vector3d(hitLocation.x, hitLocation.y, hitLocation.z);
                var asset = GlyphAsset.of(state.getTriggeringGlyph(), ShatterGlyph.class);
                ShatterGlyph.renderShardHit(asset, hitPos, hexContext, buffer);
            }

            ctx.getState().state = InteractionState.Finished;
        } catch (Exception e) {
            LOGGER.atSevere().withCause(e).log("[hexcode] HexShatterBounceInteraction failed: %s", e.getMessage());
            ctx.getState().state = InteractionState.Failed;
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
