package com.riprod.hexcode.plugins.hexCore.contexts.unlocking;

import com.riprod.hexcode.core.common.pedestal.constants.PedestalState;
import com.riprod.hexcode.core.common.pedestal.interfaces.PedestalContext;
import com.riprod.hexcode.plugins.hexCore.contexts.unlocking.components.UnlockingState;

public final class UnlockingContext implements PedestalContext {

    @Override
    public int getPriority() {
        return UnlockingState.PRIORITY;
    }

    @Override
    public PedestalState getPedestalState() {
        return PedestalState.SELECTING;
    }
}
