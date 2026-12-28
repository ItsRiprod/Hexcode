package com.riprod.hexcode.plugins.elementalism.glyphs.fortify.handlers;

import java.util.List;

import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.core.common.construct.component.ConstructTickContext;
import com.riprod.hexcode.core.common.construct.component.HexStatus;
import com.riprod.hexcode.core.common.construct.handler.ConstructHandler;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.variables.EntityVar;
import com.riprod.hexcode.plugins.elementalism.glyphs.fortify.FortifyState;
import com.riprod.hexcode.plugins.elementalism.glyphs.fortify.components.FortifyWardComponent;
import com.riprod.hexcode.utils.VfxUtil;

public class FortifyConstructHandler implements ConstructHandler<FortifyState> {

    @Override
    public boolean onTick(float dt, HexStatus<FortifyState> status, ConstructTickContext ctx) {
        var state = status.getState();
        if (state == null || state.isConsumed() || state.isExpired()) {
            return true;
        }
        if (VfxUtil.isEffectRemoved(ctx.getBuffer(), ctx.getEntityRef(), state.getEffectId())) {
            return true;
        }
        state.tick(dt);
        drainSustain(dt, status);
        return state.isExpired();
    }

    @Override
    public void onCleanup(HexStatus<FortifyState> status, ConstructTickContext ctx) {
        var target = ctx.getEntityRef();
        if (target == null || !target.isValid()) {
            return;
        }
        ctx.getBuffer().tryRemoveComponent(target, FortifyWardComponent.getComponentType());
        var state = status.getState();
        if (state != null) {
            VfxUtil.removeEffect(ctx.getBuffer(), target, state.getEffectId());
        }
    }

    @Override
    public void onEnd(HexStatus<FortifyState> status, ConstructTickContext ctx) {
        onCleanup(status, ctx);
        var hexContext = status.getHexContext();
        var state = status.getState();
        if (state == null) {
            HexExecuter.endBranch(hexContext);
            return;
        }
        hexContext.updateRuntimeAccessors(ctx.getBuffer());
        if (state.getAttacker() != null) {
            writeAttacker(state.getAttacker(), status, hexContext);
        }
        HexExecuter.continueExecution(state.getNextGlyphIds(), hexContext);
    }

    private static void writeAttacker(EntityVar attacker, HexStatus<FortifyState> status, HexContext hexContext) {
        var trigger = status.getTriggeringGlyph();
        if (trigger != null) {
            trigger.writeOutput(attacker, hexContext);
        } else {
            hexContext.setDefaultVariable(attacker);
        }
    }

    @Override
    public List<String> getPendingNextGlyphIds(HexStatus<FortifyState> status) {
        var state = status.getState();
        return state != null ? state.getNextGlyphIds() : List.of();
    }

    @Override
    public void setPendingNextGlyphIds(HexStatus<FortifyState> status, List<String> ids) {
        var state = status.getState();
        if (state != null) {
            state.setNextGlyphIds(ids);
        }
    }
}
