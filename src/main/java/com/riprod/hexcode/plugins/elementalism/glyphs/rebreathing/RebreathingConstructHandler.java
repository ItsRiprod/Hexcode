package com.riprod.hexcode.plugins.elementalism.glyphs.rebreathing;

import java.util.List;

import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.core.common.construct.component.ConstructTickContext;
import com.riprod.hexcode.core.common.construct.component.HexStatus;
import com.riprod.hexcode.core.common.construct.handler.ConstructHandler;
import com.riprod.hexcode.utils.VfxUtil;

public class RebreathingConstructHandler implements ConstructHandler<RebreathingState> {

    @Override
    public boolean onTick(float dt, HexStatus<RebreathingState> status, ConstructTickContext ctx) {
        var state = status.getState();
        if (state == null || state.isExpired()) {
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
    public void onCleanup(HexStatus<RebreathingState> status, ConstructTickContext ctx) {
        var state = status.getState();
        if (state != null) {
            VfxUtil.removeEffect(ctx.getBuffer(), ctx.getEntityRef(), state.getEffectId());
        }
    }

    @Override
    public void onEnd(HexStatus<RebreathingState> status, ConstructTickContext ctx) {
        onCleanup(status, ctx);
        var hexContext = status.getHexContext();
        var state = status.getState();
        if (state == null) {
            HexExecuter.endBranch(hexContext);
            return;
        }
        hexContext.updateRuntimeAccessors(ctx.getBuffer());
        HexExecuter.continueExecution(state.getNextGlyphIds(), hexContext);
    }

    @Override
    public List<String> getPendingNextGlyphIds(HexStatus<RebreathingState> status) {
        var state = status.getState();
        return state != null ? state.getNextGlyphIds() : List.of();
    }

    @Override
    public void setPendingNextGlyphIds(HexStatus<RebreathingState> status, List<String> ids) {
        var state = status.getState();
        if (state != null) {
            state.setNextGlyphIds(ids);
        }
    }
}
