package com.riprod.hexcode.core.common.pedestal.registries;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.riprod.hexcode.core.common.pedestal.interfaces.PedestalContext;

public final class PedestalContextRegistry {

    private static final Map<String, PedestalContext> CONTEXTS = new HashMap<>();

    private PedestalContextRegistry() {
    }

    public static void register(@Nonnull String id, @Nonnull PedestalContext context) {
        if (CONTEXTS.putIfAbsent(id, context) != null) {
            throw new IllegalArgumentException("duplicate pedestal context id: " + id);
        }
    }

    @Nullable
    public static PedestalContext get(@Nullable String id) {
        return CONTEXTS.get(id);
    }

    @Nonnull
    public static Map<String, PedestalContext> getAll() {
        return Collections.unmodifiableMap(CONTEXTS);
    }
}
