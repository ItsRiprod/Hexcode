package com.riprod.hexcode.plugins.hexCore.contexts.crafting;

import javax.annotation.Nullable;

import com.riprod.hexcode.core.common.pedestal.constants.PedestalState;
import com.riprod.hexcode.core.common.pedestal.interfaces.PedestalContext;
import com.riprod.hexcode.core.common.pedestal.session.HexcodeSessionComponent;
import com.riprod.hexcode.plugins.hexCore.contexts.crafting.component.CraftingState;
import com.riprod.hexcode.plugins.hexCore.contexts.selecting.component.SelectingState;

public final class CraftingContext implements PedestalContext {

    @Override
    public int getPriority() {
        return CraftingState.PRIORITY;
    }

    @Override
    public PedestalState getPedestalState() {
        return PedestalState.CRAFTING;
    }

    @Override
    public String getJoinContext() {
        return CraftingState.CONTEXT_ID;
    }

    @Nullable
    @Override
    public String getReturnContext(HexcodeSessionComponent session) {
        var profile = session.getProfile();
        return profile != null && profile.isSkipSelecting(session.getStoredItem())
                ? null
                : SelectingState.CONTEXT_ID;
    }
}
