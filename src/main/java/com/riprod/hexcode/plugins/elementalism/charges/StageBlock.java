package com.riprod.hexcode.plugins.elementalism.charges;

import java.util.List;

import org.joml.Vector3i;

import com.hypixel.hytale.codec.lookup.CodecMapCodec;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.execution.context.HexContext;

public abstract class StageBlock {
    public static final CodecMapCodec<StageBlock> CODEC = new CodecMapCodec<>("Type");

    public abstract boolean apply(Vector3i block, HexContext ctx, CommandBuffer<EntityStore> buffer, Runnable settled);

    public static boolean applyAll(List<StageBlock> parts, Vector3i block, HexContext ctx,
            CommandBuffer<EntityStore> buffer) {
        return applyAll(parts, block, ctx, buffer, () -> {
        });
    }

    public static boolean applyAll(List<StageBlock> parts, Vector3i block, HexContext ctx,
            CommandBuffer<EntityStore> buffer, Runnable settled) {
        var pending = new Pending(settled);
        var changed = false;
        for (var part : parts) {
            pending.count++;
            if (part.apply(block, ctx, buffer, pending::settle)) {
                changed = true;
            } else {
                pending.count--;
            }
        }
        if (changed) {
            pending.settle();
        }
        return changed;
    }

    private static final class Pending {
        private final Runnable settled;
        private int count = 1;

        private Pending(Runnable settled) {
            this.settled = settled;
        }

        private void settle() {
            this.count--;
            if (this.count == 0) {
                this.settled.run();
            }
        }
    }
}
