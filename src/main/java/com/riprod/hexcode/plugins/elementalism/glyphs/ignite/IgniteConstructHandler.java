package com.riprod.hexcode.plugins.elementalism.glyphs.ignite;

import java.util.List;

import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.core.common.construct.component.ConstructTickContext;
import com.riprod.hexcode.core.common.construct.component.HexStatus;
import com.riprod.hexcode.core.common.construct.handler.ConstructHandler;
import com.riprod.hexcode.plugins.elementalism.utils.StatusUtils;

public class IgniteConstructHandler implements ConstructHandler<IgniteState> {

    @Override
    public boolean onTick(float dt, HexStatus<IgniteState> status, ConstructTickContext ctx) {
        var state = status.getState();
        if (state == null || state.isExpired()) {
            return true;
        }
        if (!StatusUtils.hasEntity(ctx.getEntityRef(), state.getStatusId(), ctx.getBuffer())) {
            return true;
        }
        state.tick(dt);
        drainSustain(dt, status);
        return state.isExpired();
    }

    @Override
    public void onEnd(HexStatus<IgniteState> status, ConstructTickContext ctx) {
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
    public List<String> getPendingNextGlyphIds(HexStatus<IgniteState> status) {
        var state = status.getState();
        return state != null ? state.getNextGlyphIds() : List.of();
    }

    @Override
    public void setPendingNextGlyphIds(HexStatus<IgniteState> status, List<String> ids) {
        var state = status.getState();
        if (state != null) {
            state.setNextGlyphIds(ids);
        }
    }
}
