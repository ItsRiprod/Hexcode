package com.riprod.hexcode.plugins.hexCore.glyphs.utilities.component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;

import javax.annotation.Nullable;

import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.SlotConfig;
import com.riprod.hexcode.core.common.glyphs.registry.SlotSchema;
import com.riprod.hexcode.core.common.hexes.component.Hex;
import com.riprod.hexcode.core.common.node.NodeConfig;
import com.riprod.hexcode.plugins.hexCore.contexts.crafting.nodes.slot.named.NamedSlot;
import com.riprod.hexcode.plugins.hexCore.glyphs.utilities.slot.SlotGlyph;
import com.riprod.hexcode.plugins.hexCore.glyphs.utilities.slot.SlotGlyphSlots;

public final class ComponentPorts {

    public record Port(String name, int mode, Glyph slotGlyph) {

        public boolean isFlow() {
            return mode == SlotGlyph.MODE_NEXT;
        }

        @Nullable
        public SlotConfig config() {
            var id = switch (mode) {
                case SlotGlyph.MODE_INPUT -> "Input";
                case SlotGlyph.MODE_TRILEAN -> "Boolean";
                default -> "Next";
            };
            return NodeConfig.getAssetMap().getAsset(id) instanceof SlotConfig config ? config : null;
        }
    }

    private ComponentPorts() {
    }

    public static List<Port> list(Hex payload) {
        var slotGlyphs = new ArrayList<Glyph>();
        for (Glyph glyph : payload.getGlyphs()) {
            if (SlotGlyph.isSlotGlyph(glyph)) slotGlyphs.add(glyph);
        }
        slotGlyphs.sort(Comparator.comparingDouble((Glyph g) -> g.getPosition().y)
                .thenComparing(Glyph::getId));

        var ports = new ArrayList<Port>(slotGlyphs.size());
        var used = new HashSet<String>();
        int nextCount = 0;
        int inputCount = 0;
        int toggleCount = 0;
        for (Glyph slotGlyph : slotGlyphs) {
            int mode = SlotGlyph.mode(slotGlyph);
            String base = portName(slotGlyph);
            if (base == null || base.isBlank()) {
                base = switch (mode) {
                    case SlotGlyph.MODE_INPUT -> "Input_" + ++inputCount;
                    case SlotGlyph.MODE_TRILEAN -> "Toggle_" + ++toggleCount;
                    default -> "Next_" + ++nextCount;
                };
            }
            String name = base;
            int suffix = 2;
            while (!used.add(name)) {
                name = base + "_" + suffix++;
            }
            ports.add(new Port(name, mode, slotGlyph));
        }
        return ports;
    }

    public static SlotSchema schema(Glyph instance) {
        Hex view = instance.payloadView(null);
        if (view == null) return SlotSchema.EMPTY;
        var configs = new LinkedHashMap<String, SlotConfig>();
        var ports = list(view);
        for (var port : ports) {
            var config = port.config();
            if (config != null) configs.put(port.name(), config);
        }
        var folders = new LinkedHashMap<String, String>();
        for (var port : ports) {
            var folder = port.slotGlyph().getSlot(SlotGlyphSlots.FOLDER);
            var link = folder != null ? folder.getFirstLink() : null;
            if (link == null) continue;
            for (var parent : ports) {
                if (parent.slotGlyph().getId().equals(link)) folders.put(port.name(), parent.name());
            }
        }
        return new SlotSchema(configs, folders);
    }

    @Nullable
    private static String portName(Glyph slotGlyph) {
        return slotGlyph.getSlot(SlotGlyphSlots.NAME) instanceof NamedSlot named
                ? named.getValue() : null;
    }
}
