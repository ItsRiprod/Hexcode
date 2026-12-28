package com.riprod.hexcode.plugins.hexCore.contexts.crafting.nodes.slot;

import java.util.ArrayList;
import java.util.UUID;

import javax.annotation.Nullable;

import com.hypixel.hytale.protocol.InteractionState;
import com.hypixel.hytale.server.core.modules.debug.DebugUtils;
import com.riprod.hexcode.core.common.glyphs.registry.SlotSchema;
import com.riprod.hexcode.core.common.hover.utils.HoverableUtils;

import com.hypixel.hytale.builtin.beam.AttachedBeam;
import com.hypixel.hytale.builtin.beam.BeamComponent;
import com.hypixel.hytale.builtin.mounts.MountedComponent;
import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.math.shape.Box;
import org.joml.Vector3f;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.modules.entity.component.BoundingBox;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.tracker.NetworkId;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import com.riprod.hexcode.core.common.glyphs.component.GlyphComponent;
import com.riprod.hexcode.utils.MountUtils;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.modules.entity.component.DisplayNameComponent;
import com.riprod.hexcode.core.common.hover.component.HoverableComponent;
import com.riprod.hexcode.core.common.hover.component.HoverableType;
import com.riprod.hexcode.core.common.utilities.component.DebugComponent;
import com.riprod.hexcode.plugins.hexCore.contexts.crafting.nodes.slot.trilean.TrileanSlot;
import com.riprod.hexcode.plugins.hexCore.contexts.crafting.nodes.slot.trilean.TrileanSlotHandler;
import com.riprod.hexcode.plugins.hexCore.contexts.utils.RadialPositionUtil;
import com.riprod.hexcode.core.common.node.component.NodeComponent;
import com.riprod.hexcode.core.common.node.component.SlotComponent;

public class SlotNodeHandler extends BaseSlotHandler {
    public static final SlotNodeHandler INSTANCE = new SlotNodeHandler();

    public static final double SLOT_SCALE = 0.2;
    private static final float SLOT_RESPAWN_INTERVAL = 0.5f;
    private static final float SLOT_RADIUS = 0.6f;
    private static final Vector3f GLYPH_LEFT = new Vector3f(-1f, 0f, 0f);
    private static final Vector3f GLYPH_UP = new Vector3f(0f, 1f, 0f);

    @Override
    public InteractionState click(CommandBuffer<EntityStore> accessor, Ref<EntityStore> node,
            Ref<EntityStore> playerRef) {
        var slotComp = accessor.getComponent(node, SlotComponent.getComponentType());
        var glyphComp = glyphOf(accessor, node);
        if (slotComp == null || glyphComp == null) return InteractionState.Failed;

        if (glyphComp.getGlyph().slotSchema().isFolder(slotComp.getSlotKey())) {
            toggleFolder(accessor, node, slotComp.getSlotKey(), glyphComp);
        }
        syncBeams(accessor, node);
        return InteractionState.Finished;
    }

    private void toggleFolder(CommandBuffer<EntityStore> accessor, Ref<EntityStore> node, String key,
            GlyphComponent glyphComp) {
        var glyphRef = HoverableUtils.getGlyphFromHoverable(accessor, node);
        var closing = key.equals(glyphComp.getOpenFolder());
        glyphComp.setOpenFolder(closing ? glyphComp.getGlyph().slotSchema().folders().get(key) : key);

        glyphComp.getSlotEntityRefs().remove(node);
        despawnSlotsForGlyph(accessor, glyphRef);
        glyphComp.getSlotEntityRefs().add(node);
        spawnRing(accessor, glyphRef, glyphComp, key);
        syncBeams(accessor, glyphRef);
    }

    public void spawnSlotsForGlyph(CommandBuffer<EntityStore> accessor, Ref<EntityStore> glyphRef) {
        var glyphComp = accessor.getComponent(glyphRef, GlyphComponent.getComponentType());
        if (glyphComp == null) return;

        var glyph = glyphComp.getGlyph();
        for (var entry : glyph.effectiveSlots().entrySet()) {
            var key = entry.getKey();
            var slot = glyph.getOrCreateSlot(key);
            if (slot == null) continue;
            if (glyph.isComponentInstance()) {
                slot = entry.getValue().createFrom(slot);
                slot.setRawDisplayName(key);
                glyph.getSlots().put(key, slot);
            }
            slot.hydrateFrom(entry.getValue(), key);
        }
        spawnRing(accessor, glyphRef, glyphComp, null);
    }

    private void spawnRing(CommandBuffer<EntityStore> accessor, Ref<EntityStore> glyphRef,
            GlyphComponent glyphComp, @Nullable String kept) {
        var glyphTransform = accessor.getComponent(glyphRef, TransformComponent.getComponentType());
        if (glyphTransform == null) return;

        var schema = glyphComp.getGlyph().slotSchema();
        var ring = glyphComp.visibleSlots(schema);
        var offsets = RadialPositionUtil.calculateOffsets(ring.size(), SLOT_RADIUS,
                ringAngle(schema, glyphComp.getOpenFolder()), GLYPH_LEFT, GLYPH_UP);
        for (int i = 0; i < ring.size(); i++) {
            if (ring.get(i).equals(kept)) continue;
            glyphComp.getSlotEntityRefs().add(spawnSlotEntityAt(accessor, glyphRef, ring.get(i), schema,
                    offsets.get(i), glyphTransform, glyphComp));
        }
    }

    private static float ringAngle(SlotSchema schema, @Nullable String openFolder) {
        if (openFolder == null) return 0f;
        var outer = schema.folders().get(openFolder);
        var ring = schema.ring(outer);
        return ringAngle(schema, outer) + (float) (2 * Math.PI * ring.indexOf(openFolder) / ring.size());
    }

    private Ref<EntityStore> spawnSlotEntityAt(CommandBuffer<EntityStore> accessor,
            Ref<EntityStore> parentRef, String slotKey, SlotSchema schema, Vector3f offset,
            TransformComponent parentTransform, GlyphComponent glyphComp) {
        var slot = glyphComp.getGlyph().getSlot(slotKey);
        var slotPos = MountUtils.worldPosition(parentTransform, offset);

        Holder<EntityStore> holder = EntityStore.REGISTRY.newHolder();

        holder.addComponent(TransformComponent.getComponentType(),
                new TransformComponent(slotPos, new Rotation3f()));

        holder.addComponent(SlotComponent.getComponentType(), new SlotComponent(slotKey));

        DebugComponent debug = new DebugComponent(
                slot.getShape(), slot.getColor(), SLOT_SCALE, SLOT_RESPAWN_INTERVAL);
        if (slot instanceof TrileanSlot booleanSlot) {
            TrileanSlotHandler.styleMarker(debug, booleanSlot);
        }
        if (schema.isFolder(slotKey)) {
            debug.setFlags(DebugUtils.FLAG_NONE);
        }
        holder.addComponent(DebugComponent.getComponentType(), debug);

        Box slotBox = new Box(-SLOT_SCALE, -SLOT_SCALE, -SLOT_SCALE,
                SLOT_SCALE, SLOT_SCALE, SLOT_SCALE);
        holder.addComponent(BoundingBox.getComponentType(), new BoundingBox(slotBox));

        holder.addComponent(UUIDComponent.getComponentType(), new UUIDComponent(UUID.randomUUID()));
        holder.ensureComponent(EntityStore.REGISTRY.getNonSerializedComponentType());

        int networkId = accessor.getExternalData().takeNextNetworkId();
        holder.addComponent(NetworkId.getComponentType(), new NetworkId(networkId));

        HoverableComponent hoverable = new HoverableComponent(HoverableType.NODE);
        hoverable.setHintText("description", Message.translation(slot.displayDescription()));
        holder.addComponent(HoverableComponent.getComponentType(), hoverable);
        holder.addComponent(DisplayNameComponent.getComponentType(),
                new DisplayNameComponent(slot.displayMessage()));

        holder.addComponent(NodeComponent.getComponentType(),
                new NodeComponent(parentRef, schema.configs().get(slotKey).getId()));

        holder.addComponent(MountedComponent.getComponentType(),
                MountUtils.attach(parentRef, new Vector3f(offset.x, offset.y, offset.z)));

        var beams = linkBeams(hexOf(accessor, glyphComp), glyphComp, schema, slotKey);
        holder.addComponent(BeamComponent.getComponentType(),
                new BeamComponent(beams.toArray(AttachedBeam[]::new)));

        return accessor.addEntity(holder, AddReason.SPAWN);
    }

    public void despawnSlotsForGlyph(CommandBuffer<EntityStore> accessor, Ref<EntityStore> glyphRef) {
        GlyphComponent glyphComp = accessor.getComponent(glyphRef, GlyphComponent.getComponentType());
        if (glyphComp == null) return;

        for (Ref<EntityStore> slotRef : glyphComp.getSlotEntityRefs()) {
            if (slotRef == null || !slotRef.isValid()) continue;
            accessor.tryRemoveEntity(slotRef, RemoveReason.REMOVE);
        }
        glyphComp.getSlotEntityRefs().clear();
    }
}
