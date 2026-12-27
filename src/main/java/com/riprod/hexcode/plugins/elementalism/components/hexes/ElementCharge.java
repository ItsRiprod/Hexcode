package com.riprod.hexcode.plugins.elementalism.components.hexes;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.riprod.hexcode.core.common.execution.context.HexContext;

import it.unimi.dsi.fastutil.objects.Object2FloatLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2FloatOpenHashMap;

final class ElementCharge {

    final Object2FloatLinkedOpenHashMap<String> amounts = new Object2FloatLinkedOpenHashMap<>();
    final Object2FloatOpenHashMap<String> elapsed = new Object2FloatOpenHashMap<>();
    final Object2FloatOpenHashMap<String> announced = new Object2FloatOpenHashMap<>();
    private int branches;
    private boolean held;
    @Nullable
    private HexContext carrier;

    void open() {
        branches++;
    }

    boolean close() {
        return --branches <= 0;
    }

    @Nonnull
    ElementCharge hold(@Nonnull HexContext ctx) {
        if (held) {
            close();
            var half = split();
            half.open();
            return half.hold(ctx);
        }
        held = true;
        carrier = ctx;
        return this;
    }

    void release() {
        held = false;
    }

    @Nonnull
    HexContext carrier(@Nonnull HexContext last) {
        return carrier != null ? carrier : last;
    }

    @Nonnull
    private ElementCharge split() {
        amounts.replaceAll((id, amount) -> amount / 2f);
        return copy();
    }

    @Nonnull
    ElementCharge copy() {
        var copy = new ElementCharge();
        copy.amounts.putAll(amounts);
        copy.elapsed.putAll(elapsed);
        copy.announced.putAll(announced);
        return copy;
    }
}
