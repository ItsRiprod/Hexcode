package com.riprod.hexcode.plugins.elementalism.components.blocks;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.map.Short2ObjectMapCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;

import it.unimi.dsi.fastutil.shorts.Short2ObjectMap;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;
import lombok.Getter;
import lombok.Setter;

public class BlockStatusSection implements Component<ChunkStore> {
    public static final BuilderCodec<BlockStatusSection> CODEC = BuilderCodec
            .builder(BlockStatusSection.class, BlockStatusSection::new)
            .append(new KeyedCodec<>("Thaws", new Short2ObjectMapCodec<>(BlockStatusEntry.CODEC,
                    Short2ObjectOpenHashMap::new, false)),
                    BlockStatusSection::setThawing, BlockStatusSection::getThawing)
            .add()
            .build();

    @Getter
    @Setter
    private static ComponentType<ChunkStore, BlockStatusSection> componentType;

    private final Short2ObjectOpenHashMap<List<BlockStatusEntry>> entries = new Short2ObjectOpenHashMap<>();

    public boolean isEmpty() {
        return this.entries.isEmpty();
    }

    @Nullable
    public List<BlockStatusEntry> get(int index) {
        return this.entries.get((short) index);
    }

    public List<BlockStatusEntry> getOrCreate(int index) {
        return this.entries.computeIfAbsent((short) index, k -> new ArrayList<>(2));
    }

    public void prune(int index, int blockId) {
        var list = get(index);
        if (list == null) {
            return;
        }
        list.removeIf(entry -> entry.getBlockId() != blockId && !entry.thaws());
        if (list.isEmpty()) {
            this.entries.remove((short) index);
        }
    }

    public boolean remove(int index, BlockStatusEntry entry) {
        var list = get(index);
        if (list == null || !list.contains(entry)) {
            return false;
        }
        if (entry.thaws()) {
            entry.expire();
            return true;
        }
        list.remove(entry);
        if (list.isEmpty()) {
            this.entries.remove((short) index);
        }
        return true;
    }

    public Short2ObjectMap<List<BlockStatusEntry>> entries() {
        return this.entries;
    }

    private void setThawing(Short2ObjectMap<BlockStatusEntry> thawing) {
        thawing.forEach((index, entry) -> getOrCreate(index).add(entry));
    }

    private Short2ObjectMap<BlockStatusEntry> getThawing() {
        var thawing = new Short2ObjectOpenHashMap<BlockStatusEntry>();
        this.entries.forEach((index, list) -> list.stream().filter(BlockStatusEntry::thaws)
                .forEach(entry -> thawing.put(index, entry)));
        return thawing;
    }

    @Nonnull
    @Override
    public BlockStatusSection clone() {
        var copy = new BlockStatusSection();
        for (var entry : this.entries.short2ObjectEntrySet()) {
            var list = new ArrayList<BlockStatusEntry>(entry.getValue().size());
            for (var status : entry.getValue()) {
                list.add(status.copy());
            }
            copy.entries.put(entry.getShortKey(), list);
        }
        return copy;
    }
}
