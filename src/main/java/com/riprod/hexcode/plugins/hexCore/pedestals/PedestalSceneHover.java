package com.riprod.hexcode.plugins.hexCore.pedestals;

import com.riprod.hexcode.core.common.node.NodeRouter;
import com.riprod.hexcode.core.common.hover.component.HoverableComponent;
import com.riprod.hexcode.core.common.glyphs.component.GlyphComponent;
import com.hypixel.hytale.server.core.universe.world.ParticleUtil;
import org.joml.Vector3d;
import java.util.List;
import java.util.Objects;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.spatial.SpatialResource;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.api.event.HoverChangeEvent;
import com.riprod.hexcode.core.common.hexes.component.HexComponent;
import com.riprod.hexcode.core.common.obelisk.system.ObeliskDispatcher;
import com.riprod.hexcode.core.common.pedestal.component.PedestalBlockComponent;
import com.riprod.hexcode.core.common.pedestal.component.HexcasterCraftingComponent;
import com.riprod.hexcode.core.common.pedestal.session.HexcodeSessionComponent;
import com.riprod.hexcode.utils.TargetFilter;

public final class PedestalSceneHover {

    private static final String HOVER_PARTICLE = "Object_Hover";
    private static final double HOVER_REACH = 8.0;

    private PedestalSceneHover() {
    }

    public static void tick(CommandBuffer<EntityStore> buffer, float dt, Ref<EntityStore> player,
            PedestalBlockComponent pedestal, HexcodeSessionComponent session) {
        HexcasterCraftingComponent craftingComp = buffer.getComponent(player,
                HexcasterCraftingComponent.getComponentType());
        if (craftingComp == null)
            return;

        List<Ref<EntityStore>> nodes = SpatialResource.getThreadLocalReferenceList();
        nodes.addAll(session.getHexPreviewRefs());
        nodes.add(session.getAnchorNodeRef());

        var hexRef = session.getActiveContainerRef();
        var hexComp = hexRef != null && hexRef.isValid()
                ? buffer.getComponent(hexRef, HexComponent.getComponentType())
                : null;
        if (hexComp != null) {
            for (var glyphRef : hexComp.getChildGlyphRefs().values()) {
                if (!glyphRef.isValid())
                    continue;
                nodes.add(glyphRef);
                nodes.addAll(buffer.getComponent(glyphRef, GlyphComponent.getComponentType()).getSlotEntityRefs());
            }
        }
        nodes.remove(craftingComp.getDraggingRef());

        var targetRef = TargetFilter.getSmallestTarget(player, nodes, buffer, HOVER_REACH);

        Ref<EntityStore> previousHovered = craftingComp.getHoveredRef();
        boolean changed = !Objects.equals(targetRef, previousHovered);

        if (changed) {

            unhover(buffer, previousHovered, player);

            craftingComp.setHoveredRef(targetRef);
            pedestal.setTickLength(HOVER_PARTICLE, 1f);

            hover(buffer, targetRef, player);
            HytaleServer.get().getEventBus().dispatchFor(HoverChangeEvent.class)
                    .dispatch(new HoverChangeEvent(player, targetRef, previousHovered));

            if (previousHovered != null)
                ObeliskDispatcher.dispatchUnhover(buffer, pedestal, player, previousHovered);
            if (targetRef != null)
                ObeliskDispatcher.dispatchHover(buffer, pedestal, player, targetRef);
        }

        hoverParticles(buffer, craftingComp.getHoveredRef(), dt, pedestal);
    }

    private static void unhover(CommandBuffer<EntityStore> accessor, Ref<EntityStore> unhoveredRef,
            Ref<EntityStore> playerRef) {
        if (unhoveredRef == null || !unhoveredRef.isValid())
            return;
        if (accessor.getComponent(unhoveredRef, HoverableComponent.getComponentType()) == null)
            return;
        NodeRouter.unhover(accessor, unhoveredRef, playerRef);
    }

    private static void hover(CommandBuffer<EntityStore> accessor, Ref<EntityStore> hovered,
            Ref<EntityStore> playerRef) {
        if (hovered == null || !hovered.isValid())
            return;
        if (accessor.getComponent(hovered, HoverableComponent.getComponentType()) == null)
            return;
        NodeRouter.hover(accessor, hovered, playerRef);
    }

    private static void hoverParticles(CommandBuffer<EntityStore> accessor, Ref<EntityStore> hovered,
            float dt, PedestalBlockComponent pedestal) {
        if (hovered == null || !hovered.isValid())
            return;
        if (accessor.getComponent(hovered, GlyphComponent.getComponentType()) == null)
            return;
        if (pedestal.getTickLength(HOVER_PARTICLE) > 0f) {
            pedestal.incrementTickLength(HOVER_PARTICLE, dt);
            return;
        }
        pedestal.setTickLength(HOVER_PARTICLE, -0.5f);
        TransformComponent transform = accessor.getComponent(hovered, TransformComponent.getComponentType());
        if (transform == null)
            return;
        Vector3d pos = transform.getPosition();
        ParticleUtil.spawnParticleEffect(HOVER_PARTICLE, pos, accessor);
    }
}
