package com.riprod.hexcode.core.common.hover.utils;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.glyphs.component.GlyphComponent;
import com.riprod.hexcode.core.common.hexes.component.HexComponent;
import com.riprod.hexcode.core.common.hover.component.HoverableComponent;
import com.riprod.hexcode.core.common.hover.component.HoverableType;
import com.riprod.hexcode.core.common.node.component.NodeComponent;

public class HoverableUtils {

    public static void ensureHoverable(CommandBuffer<EntityStore> accessor, Ref<EntityStore> ref, HoverableType type) {
        HoverableComponent comp = new HoverableComponent(type, ref);
        accessor.putComponent(ref, HoverableComponent.getComponentType(), comp);
    }

    public static void ensureHoverable(Holder<EntityStore> holder, HoverableType type) {
        holder.addComponent(HoverableComponent.getComponentType(), new HoverableComponent(type));
    }

    public static Ref<EntityStore> getGlyphFromHoverable(CommandBuffer<EntityStore> buffer,
            Ref<EntityStore> targetRef) {
        GlyphComponent glyphComp = buffer.getComponent(targetRef, GlyphComponent.getComponentType());
        if (glyphComp != null)
            return targetRef;

        NodeComponent nodeComp = buffer.getComponent(targetRef, NodeComponent.getComponentType());
        if (nodeComp != null)
            return nodeComp.getParentEntity();

        HexComponent hexComp = buffer.getComponent(targetRef, HexComponent.getComponentType());
        if (hexComp != null && hexComp.getHex() != null) {
            String firstId = hexComp.getHex().getFirstGlyphId();
            if (firstId != null) {
                return hexComp.getChildGlyphRef(firstId);
            }
        }

        return null;
    }
}
