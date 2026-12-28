package com.riprod.hexcode.plugins.hexCore.glyphs.effects.halt;

import java.util.List;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.logger.HytaleLogger;
import org.joml.Vector3d;
import com.hypixel.hytale.protocol.ChangeVelocityType;
import com.hypixel.hytale.server.core.modules.physics.component.Velocity;
import com.hypixel.hytale.server.core.modules.projectile.config.StandardPhysicsProvider;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.construct.component.ConstructTickContext;
import com.riprod.hexcode.core.common.construct.component.HexStatus;
import com.riprod.hexcode.core.common.construct.handler.ConstructHandler;
import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.utils.LogScopes;
import com.riprod.hexcode.utils.VfxUtil;

public class HaltConstructHandler implements ConstructHandler<HaltState> {

    private static final HytaleLogger LOGGER = HytaleLogger.get(LogScopes.GLYPH);

    @Override
    public boolean onTick(float dt, HexStatus<HaltState> status, ConstructTickContext ctx) {
        HaltState state = status.getState();
        if (state == null) return true;
        if (VfxUtil.isEffectRemoved(ctx.getBuffer(), ctx.getEntityRef(), state.getEffectId())) return true;
        if (state.isExpired()) return true;
        state.tick(dt);
        clampVelocity(ctx);
        drainSustain(dt, status);
        return state.isExpired();
    }

    private void clampVelocity(ConstructTickContext ctx) {
        Ref<EntityStore> target = ctx.getEntityRef();
        if (target == null || !target.isValid()) return;
        Velocity vel = ctx.getBuffer().getComponent(target, Velocity.getComponentType());
        if (vel == null) return;
        vel.getInstructions().clear();
        vel.addInstruction(new Vector3d(), null, ChangeVelocityType.Set);
    }

    @Override
    public void onEnd(HexStatus<HaltState> status, ConstructTickContext ctx) {
        cleanup(status, ctx);
        HaltState state = status.getState();
        if (state == null) {
            HexExecuter.endBranch(status.getHexContext());
            return;
        }
        status.getHexContext().updateRuntimeAccessors(ctx.getBuffer());
        HexExecuter.continueExecution(state.getNextGlyphIds(), status.getHexContext());
        LOGGER.atFine().log("halt: ended, firing %d next glyphs", state.getNextGlyphIds().size());
    }

    @Override
    public void onAbort(HexStatus<HaltState> status, ConstructTickContext ctx) {
        cleanup(status, ctx);
        LOGGER.atFine().log("halt: terminated early; chain suppressed");
    }

    @Override
    public List<String> getPendingNextGlyphIds(HexStatus<HaltState> status) {
        HaltState state = status.getState();
        return state != null ? state.getNextGlyphIds() : List.of();
    }

    @Override
    public void setPendingNextGlyphIds(HexStatus<HaltState> status, List<String> ids) {
        HaltState state = status.getState();
        if (state != null) state.setNextGlyphIds(ids);
    }

    private void cleanup(HexStatus<HaltState> status, ConstructTickContext ctx) {
        HaltState state = status.getState();
        release(ctx.getBuffer(), ctx.getEntityRef(), state != null ? state.getEffectId() : null);
    }

    public static void release(CommandBuffer<EntityStore> buffer, Ref<EntityStore> target, String effectId) {
        if (target == null || !target.isValid()) return;

        StandardPhysicsProvider physics = buffer.getComponent(
                target, StandardPhysicsProvider.getComponentType());
        if (physics != null) {
            physics.setState(StandardPhysicsProvider.STATE.ACTIVE);
        }

        if (effectId == null) return;

        VfxUtil.removeEffect(buffer, target, effectId);
    }
}
