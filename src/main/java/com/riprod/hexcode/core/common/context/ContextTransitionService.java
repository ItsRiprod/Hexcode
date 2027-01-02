package com.riprod.hexcode.core.common.context;

import javax.annotation.Nullable;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.api.context.HexContextChangeEvent;
import com.riprod.hexcode.core.common.drawing.component.DrawCaptureComponent;
import com.riprod.hexcode.core.common.stats.HexcodeEntityStatTypes;
import com.riprod.hexcode.utils.LogScopes;

public final class ContextTransitionService {
    private static final HytaleLogger LOGGER = HytaleLogger.get(LogScopes.STATE);

    private ContextTransitionService() {
    }

    public static boolean attemptEnter(CommandBuffer<EntityStore> buffer, Ref<EntityStore> player,
            String contextId, int priority) {
        if (player == null || !player.isValid() || contextId == null) {
            return false;
        }

        CasterComponent caster = buffer.getComponent(player, CasterComponent.getComponentType());
        if (caster == null) {
            caster = new CasterComponent();
            caster.setContext(contextId, priority);
            buffer.putComponent(player, CasterComponent.getComponentType(), caster);
            announce(buffer, player, null, contextId);
            return true;
        }

        String current = caster.getCurrentContext();
        if (contextId.equals(current)) {
            return true;
        }
        if (current != null && priority <= caster.getCurrentPriority()) {
            LOGGER.atFine().log("context enter rejected: %s(%d) vs active %s(%d)",
                    contextId, priority, current, caster.getCurrentPriority());
            return false;
        }

        if (current != null) {
            forfeitDrawCapture(buffer, player);
        }

        caster.setContext(contextId, priority);
        caster.clearInput();
        announce(buffer, player, current, contextId);
        return true;
    }

    public static boolean transitionFrom(CommandBuffer<EntityStore> buffer, Ref<EntityStore> player,
            String fromId, String toId, int toPriority) {
        if (player == null || !player.isValid() || fromId == null || toId == null) {
            return false;
        }

        CasterComponent caster = buffer.getComponent(player, CasterComponent.getComponentType());
        if (caster == null || !fromId.equals(caster.getCurrentContext())) {
            return false;
        }

        forfeitDrawCapture(buffer, player);
        caster.setContext(toId, toPriority);
        caster.clearInput();
        announce(buffer, player, fromId, toId);
        return true;
    }

    public static void setInContextStat(CommandBuffer<EntityStore> buffer, Ref<EntityStore> player,
            boolean inContext) {
        EntityStatMap statMap = buffer.getComponent(player, EntityStatMap.getComponentType());
        if (statMap == null) {
            return;
        }
        int index = HexcodeEntityStatTypes.getInContext();
        if (index == Integer.MIN_VALUE) {
            return;
        }
        statMap.setStatValue(index, inContext ? 1f : 0f);
    }

    public static void exit(CommandBuffer<EntityStore> buffer, Ref<EntityStore> player, String contextId) {
        if (player == null || !player.isValid() || contextId == null) {
            return;
        }

        CasterComponent caster = buffer.getComponent(player, CasterComponent.getComponentType());
        if (caster == null || !contextId.equals(caster.getCurrentContext())) {
            return;
        }

        settleDrawCapture(buffer, player);
        caster.setContext(null, 0);
        caster.clearInput();
        announce(buffer, player, contextId, null);
    }

    private static void settleDrawCapture(CommandBuffer<EntityStore> buffer, Ref<EntityStore> player) {
        DrawCaptureComponent capture = buffer.getComponent(player, DrawCaptureComponent.getComponentType());
        if (capture == null) {
            return;
        }
        cancelDragAndRemove(buffer, player, capture);
    }

    private static void forfeitDrawCapture(CommandBuffer<EntityStore> buffer, Ref<EntityStore> player) {
        DrawCaptureComponent capture = buffer.getComponent(player, DrawCaptureComponent.getComponentType());
        if (capture == null) {
            return;
        }
        capture.getStrokePoints().clear();
        capture.setStrokeActive(false);
        capture.getPendingShapes().clear();
        capture.setFinalizePending(false);
        cancelDragAndRemove(buffer, player, capture);
    }

    private static void cancelDragAndRemove(CommandBuffer<EntityStore> buffer, Ref<EntityStore> player,
            DrawCaptureComponent capture) {
        capture.setDraggingHex(null);
        capture.consumeDragReleaseRequested();
        buffer.tryRemoveComponent(player, DrawCaptureComponent.getComponentType());
    }

    private static void announce(CommandBuffer<EntityStore> buffer, Ref<EntityStore> player,
            @Nullable String previousId, @Nullable String newId) {
        LOGGER.atFine().log("context %s -> %s", previousId, newId);
        buffer.invoke(new HexContextChangeEvent(player, previousId, newId));
    }
}
