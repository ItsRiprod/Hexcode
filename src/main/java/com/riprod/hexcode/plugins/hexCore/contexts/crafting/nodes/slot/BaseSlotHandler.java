package com.riprod.hexcode.plugins.hexCore.contexts.crafting.nodes.slot;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import com.hypixel.hytale.builtin.beam.AttachedBeam;
import com.hypixel.hytale.builtin.beam.BeamComponent;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.logger.HytaleLogger;
import org.joml.Vector3f;
import com.hypixel.hytale.protocol.InteractionState;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.node.component.NodeAction;
import com.riprod.hexcode.core.common.glyphs.component.GlyphComponent;
import com.riprod.hexcode.core.common.glyphs.registry.SlotSchema;
import com.riprod.hexcode.core.common.hexes.component.HexComponent;
import com.riprod.hexcode.core.common.hover.utils.HoverableUtils;
import com.riprod.hexcode.core.common.pedestal.component.HexcasterCraftingComponent;
import com.riprod.hexcode.core.common.node.NodeConfig;
import com.riprod.hexcode.core.common.node.component.NodeComponent;
import com.riprod.hexcode.core.common.node.component.SlotComponent;
import com.riprod.hexcode.core.common.node.BaseNodeHandler;
import com.riprod.hexcode.utils.LogScopes;

public abstract class BaseSlotHandler extends BaseNodeHandler {
    private static final HytaleLogger LOGGER = HytaleLogger.get(LogScopes.CRAFT);
    private static final float DRAG_REACH = 2f;

    @Override
    public InteractionState enter(CommandBuffer<EntityStore> accessor, Ref<EntityStore> node,
            Ref<EntityStore> playerRef) {
        NodeComponent nodeComp = accessor.getComponent(node, NodeComponent.getComponentType());
        HexcasterCraftingComponent craftingComp = accessor.getComponent(playerRef,
                HexcasterCraftingComponent.getComponentType());
        if (nodeComp == null || craftingComp == null) return InteractionState.Failed;

        Ref<EntityStore> parentRef = nodeComp.getParentEntity();
        if (parentRef == null || !parentRef.isValid()) return InteractionState.Failed;

        var config = NodeConfig.getAssetMap().getAsset(nodeComp.getConfigId());
        var beams = accessor.getComponent(node, BeamComponent.getComponentType());
        if (config != null && beams != null && config.linkBeamIndex() >= 0) {
            beams.add(AttachedBeam.toEntity(config.linkBeamIndex(), config.getLinkBeamScale(), null,
                    new Vector3f(), playerRef, "Head", new Vector3f(0f, 0f, DRAG_REACH)));
        }

        craftingComp.setDraggingRef(node);
        return InteractionState.Finished;
    }

    @Override
    @Nullable
    public NodeAction exit(CommandBuffer<EntityStore> accessor, Ref<EntityStore> nodeRef,
            Ref<EntityStore> playerRef) {
        HexcasterCraftingComponent craftingComp = accessor.getComponent(playerRef,
                HexcasterCraftingComponent.getComponentType());
        if (craftingComp == null) return null;

        Ref<EntityStore> dropTargetRef = craftingComp.getHoveredRef();
        craftingComp.setDraggingRef(null);
        craftingComp.setDragTickCount(0);

        var result = link(accessor, nodeRef, dropTargetRef);
        syncBeams(accessor, nodeRef);
        return result;
    }

    @Nullable
    private static NodeAction link(CommandBuffer<EntityStore> accessor, Ref<EntityStore> nodeRef,
            Ref<EntityStore> dropTargetRef) {
        var source = glyphOf(accessor, nodeRef);
        var target = glyphOf(accessor, dropTargetRef);
        var slotComp = accessor.getComponent(nodeRef, SlotComponent.getComponentType());
        if (source == null || target == null || source == target || slotComp == null) return NodeAction.DROP;

        var key = slotComp.getSlotKey();
        var slot = source.getGlyph().getSlot(key);
        if (slot != null && slot.isUnique() && slot.getLinks().length >= 1) {
            LOGGER.atFine().log("slot: rejected link to unique slot '%s' on %s (already has %d link(s))",
                    key, source.getGlyphId(), slot.getLinks().length);
            return null;
        }
        source.getGlyph().addSlotLink(key, target.getId());
        LOGGER.atFine().log("slot: connected '%s' on %s to glyph %s", key, source.getGlyphId(), target.getId());
        return NodeAction.LINK;
    }

    @Override
    @Nullable
    public NodeAction ability(CommandBuffer<EntityStore> accessor, Ref<EntityStore> nodeRef,
            InteractionType inputType, Ref<EntityStore> playerRef) {
        if (inputType != InteractionType.Ability1) return null;

        var slotComp = accessor.getComponent(nodeRef, SlotComponent.getComponentType());
        var glyphComp = glyphOf(accessor, nodeRef);
        if (slotComp == null || glyphComp == null) return null;

        var linked = false;
        var schema = glyphComp.getGlyph().slotSchema();
        for (var key : schema.carriedBy(slotComp.getSlotKey(), glyphComp.visibleSlots(schema))) {
            linked |= glyphComp.getGlyph().hasLinks(key);
            glyphComp.getGlyph().clearSlot(key);
        }
        syncBeams(accessor, nodeRef);
        return linked ? NodeAction.UNLINK : NodeAction.DELETE;
    }

    @Nullable
    protected static GlyphComponent glyphOf(CommandBuffer<EntityStore> accessor, @Nullable Ref<EntityStore> nodeRef) {
        var glyphRef = nodeRef != null && nodeRef.isValid()
                ? HoverableUtils.getGlyphFromHoverable(accessor, nodeRef) : null;
        return glyphRef != null && glyphRef.isValid()
                ? accessor.getComponent(glyphRef, GlyphComponent.getComponentType()) : null;
    }

    @Nullable
    public static HexComponent hexOf(CommandBuffer<EntityStore> accessor, GlyphComponent glyphComp) {
        var hexRef = glyphComp.getHexRef();
        return hexRef != null ? accessor.getComponent(hexRef, HexComponent.getComponentType()) : null;
    }

    public static void syncBeams(CommandBuffer<EntityStore> accessor, Ref<EntityStore> nodeRef) {
        var beams = nodeRef.isValid() ? accessor.getComponent(nodeRef, BeamComponent.getComponentType()) : null;
        if (beams == null) return;

        var glyphComp = glyphOf(accessor, nodeRef);
        var slotComp = accessor.getComponent(nodeRef, SlotComponent.getComponentType());
        beams.set(glyphComp == null ? List.of() : linkBeams(hexOf(accessor, glyphComp), glyphComp,
                glyphComp.getGlyph().slotSchema(), slotComp != null ? slotComp.getSlotKey() : null));
    }

    public static List<AttachedBeam> linkBeams(@Nullable HexComponent hexComp, GlyphComponent glyphComp,
            SlotSchema schema, @Nullable String node) {
        if (hexComp == null) return List.of();
        var glyph = glyphComp.getGlyph();
        var beams = new ArrayList<AttachedBeam>();
        for (var key : schema.carriedBy(node, glyphComp.visibleSlots(schema))) {
            var config = schema.configs().get(key);
            var index = config.linkBeamIndex();
            if (index < 0) continue;
            for (var link : glyph.getLinks(key)) {
                var target = hexComp.getChildGlyphRef(link);
                if (target != null) {
                    beams.add(AttachedBeam.toEntity(index, config.getLinkBeamScale(), null, target, null));
                }
            }
        }
        return beams;
    }
}
