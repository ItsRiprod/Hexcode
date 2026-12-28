package com.riprod.hexcode.plugins.elementalism.components.blocks;

import javax.annotation.Nullable;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.riprod.hexcode.core.common.effects.component.SustainState;
import com.riprod.hexcode.plugins.elementalism.components.assets.StatusAsset;

public final class BlockStatusEntry {
    public static final BuilderCodec<BlockStatusEntry> CODEC;

    private String statusId;
    private float remaining;
    private final SustainState sustain = new SustainState();
    private int blockId;
    @Nullable
    private String thawFluid;
    private byte thawLevel;

    private BlockStatusEntry() {
    }

    public BlockStatusEntry(String statusId, float remaining, int blockId) {
        this.statusId = statusId;
        this.remaining = remaining;
        this.blockId = blockId;
    }

    public String getStatusId() {
        return this.statusId;
    }

    public int getBlockId() {
        return this.blockId;
    }

    public void extend(float duration) {
        this.remaining += duration;
    }

    public void expire() {
        this.remaining = 0f;
    }

    public boolean advance(float dt) {
        this.remaining -= dt;
        return this.remaining > 0f && StatusAsset.getAssetMap().getAsset(this.statusId) != null;
    }

    public SustainState getSustain() {
        return this.sustain;
    }

    private void thawInto(String fluidId, byte level) {
        this.thawFluid = fluidId;
        this.thawLevel = level;
    }

    public boolean thaws() {
        return this.thawFluid != null;
    }

    @Nullable
    public String getThawFluid() {
        return this.thawFluid;
    }

    public byte getThawLevel() {
        return this.thawLevel;
    }

    @Nullable
    private String blockKey() {
        var blockType = BlockType.getAssetMap().getAsset(this.blockId);
        return blockType != null ? blockType.getId() : null;
    }

    BlockStatusEntry copy() {
        var copy = new BlockStatusEntry(this.statusId, this.remaining, this.blockId);
        copy.thawInto(this.thawFluid, this.thawLevel);
        return copy;
    }

    static {
        CODEC = BuilderCodec.builder(BlockStatusEntry.class, BlockStatusEntry::new)
                .append(new KeyedCodec<>("Status", Codec.STRING),
                        (e, v) -> e.statusId = v, e -> e.statusId)
                .add()
                .append(new KeyedCodec<>("Remaining", Codec.FLOAT),
                        (e, v) -> e.remaining = v, e -> e.remaining)
                .add()
                .append(new KeyedCodec<>("Block", Codec.STRING),
                        (e, v) -> e.blockId = BlockType.getAssetMap().getIndex(v),
                        BlockStatusEntry::blockKey)
                .add()
                .append(new KeyedCodec<>("ThawFluid", Codec.STRING),
                        (e, v) -> e.thawFluid = v, e -> e.thawFluid)
                .add()
                .append(new KeyedCodec<>("ThawLevel", Codec.BYTE),
                        (e, v) -> e.thawLevel = v, e -> e.thawLevel)
                .add()
                .build();
    }
}
