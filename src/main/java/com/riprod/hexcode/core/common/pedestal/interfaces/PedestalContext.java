package com.riprod.hexcode.core.common.pedestal.interfaces;

import javax.annotation.Nullable;

import com.riprod.hexcode.core.common.pedestal.constants.PedestalState;
import com.riprod.hexcode.core.common.pedestal.session.HexcodeSessionComponent;

public interface PedestalContext {

    int getPriority();

    PedestalState getPedestalState();

    @Nullable
    default String getJoinContext() {
        return null;
    }

    @Nullable
    default String getReturnContext(HexcodeSessionComponent session) {
        return null;
    }
}
