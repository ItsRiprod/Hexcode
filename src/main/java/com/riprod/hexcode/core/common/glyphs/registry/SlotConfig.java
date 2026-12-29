package com.riprod.hexcode.core.common.glyphs.registry;

import javax.annotation.Nullable;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.riprod.hexcode.core.common.effects.registry.GlyphEffects;
import com.riprod.hexcode.core.common.execution.impact.Impact;
import com.riprod.hexcode.core.common.glyphs.component.Slot;
import com.riprod.hexcode.core.common.node.NodeConfig;

public abstract class SlotConfig extends NodeConfig {

    public static final BuilderCodec<SlotConfig> BASE_CODEC = BuilderCodec
            .abstractBuilder(SlotConfig.class, NodeConfig.BASE_CODEC)
            .appendInherited(new KeyedCodec<>("Label", Codec.STRING),
                    (a, v) -> { if (v != null) a.label = v; }, a -> a.label,
                    (a, p) -> a.label = p.label)
            .add()
            .appendInherited(new KeyedCodec<>("Description", Codec.STRING),
                    (a, v) -> { if (v != null) a.description = v; }, a -> a.description,
                    (a, p) -> a.description = p.description)
            .add()
            .appendInherited(new KeyedCodec<>("Unique", Codec.BOOLEAN),
                    (a, v) -> a.unique = v, a -> a.unique,
                    (a, p) -> a.unique = p.unique)
            .add()
            .appendInherited(new KeyedCodec<>("Impact", Impact.CODEC),
                    (a, v) -> a.impact = v, a -> a.impact,
                    (a, p) -> a.impact = p.impact)
            .add()
            .appendInherited(new KeyedCodec<>("Folder", Codec.STRING),
                    (a, v) -> a.folder = v, a -> a.folder,
                    (a, p) -> a.folder = p.folder)
            .documentation("Key of the slot on the same glyph that this slot is tucked under while crafting")
            .add()
            .appendInherited(new KeyedCodec<>("Effects", GlyphEffects.CHILD_ASSET_CODEC),
                    (a, v) -> a.effectsId = v, a -> a.effectsId,
                    (a, p) -> a.effectsId = p.effectsId)
            .addValidatorLate(() -> GlyphEffects.VALIDATOR_CACHE.getValidator().late())
            .documentation("The crafting marker of the slot - hover box model, color and Sustain icon")
            .add()
            .appendInherited(new KeyedCodec<>("FolderEffects", GlyphEffects.CHILD_ASSET_CODEC),
                    (a, v) -> a.folderEffectsId = v, a -> a.folderEffectsId,
                    (a, p) -> a.folderEffectsId = p.folderEffectsId)
            .addValidatorLate(() -> GlyphEffects.VALIDATOR_CACHE.getValidator().late())
            .documentation("Sustain layer added over the marker while the slot is a folder")
            .add()
            .build();

    protected String label = "hexcode.glyphs.default.unlabeled";
    protected String description = "hexcode.glyphs.default.nodescription";
    @Nullable
    protected Boolean unique;
    @Nullable
    protected Impact impact;
    @Nullable
    protected String folder;
    @Nullable
    protected String effectsId;
    @Nullable
    protected String folderEffectsId;

    public abstract Slot create();

    public Slot createFrom(Slot persisted) {
        var typed = create();
        typed.setLinks(persisted.getLinks().clone());
        var state = persisted.encodeState();
        if (state != null) typed.decodeState(state);
        return typed;
    }

    public abstract boolean defaultUnique();

    public boolean isFlow() {
        return false;
    }

    public boolean isFoldable() {
        return true;
    }

    @Nullable
    public String getFolder() {
        return this.folder;
    }

    @Nullable
    public Double getDefaultValue() {
        return null;
    }

    @Nullable
    public String getEffectsId() {
        return this.effectsId;
    }

    @Nullable
    public GlyphEffects getFolderEffects() {
        return this.folderEffectsId != null ? GlyphEffects.getAssetMap().getAsset(this.folderEffectsId) : null;
    }

    public String getLabel() {
        return this.label;
    }

    public String getDescription() {
        return this.description;
    }

    @Nullable
    public Boolean getUnique() {
        return this.unique;
    }

    public boolean isUnique() {
        return this.unique != null ? this.unique : defaultUnique();
    }

    @Nullable
    public Impact getImpact() {
        return this.impact;
    }
}
