package com.riprod.hexcode.plugins.hexCore.contexts.selecting;

import com.riprod.hexcode.core.common.pedestal.constants.PedestalState;
import com.riprod.hexcode.core.common.pedestal.interfaces.PedestalContext;
import com.riprod.hexcode.plugins.hexCore.contexts.crafting.component.CraftingState;
import com.riprod.hexcode.plugins.hexCore.contexts.selecting.component.SelectingState;

public final class SelectingContext implements PedestalContext {

    @Override
    public int getPriority() {
        return SelectingState.PRIORITY;
    }

    @Override
    public PedestalState getPedestalState() {
        return PedestalState.SELECTING;
    }

    @Override
    public String getJoinContext() {
        return CraftingState.CONTEXT_ID;
    }
}
