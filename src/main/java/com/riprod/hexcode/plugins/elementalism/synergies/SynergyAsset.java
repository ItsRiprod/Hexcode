package com.riprod.hexcode.plugins.elementalism.synergies;

import javax.annotation.Nullable;

import com.hypixel.hytale.assetstore.AssetExtraInfo;
import com.hypixel.hytale.assetstore.AssetRegistry;
import com.hypixel.hytale.assetstore.AssetStore;
import com.hypixel.hytale.assetstore.codec.AssetBuilderCodec;
import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.assetstore.map.JsonAssetWithMap;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.riprod.hexcode.plugins.elementalism.components.assets.ElementStageIndex;
import com.riprod.hexcode.plugins.elementalism.components.assets.StatusAsset;

public class SynergyAsset implements JsonAssetWithMap<String, DefaultAssetMap<String, SynergyAsset>> {
    public static final AssetBuilderCodec<String, SynergyAsset> CODEC;
    private static AssetStore<String, SynergyAsset, DefaultAssetMap<String, SynergyAsset>> ASSET_STORE;

    protected AssetExtraInfo.Data data;
    protected String id;
    protected IdMatch existing;
    protected IdMatch incoming;
    protected SynergyOutcome entity;
    protected SynergyOutcome block;

    public static AssetStore<String, SynergyAsset, DefaultAssetMap<String, SynergyAsset>> getAssetStore() {
        if (ASSET_STORE == null) {
            ASSET_STORE = AssetRegistry.getAssetStore(SynergyAsset.class);
        }
        return ASSET_STORE;
    }

    public static DefaultAssetMap<String, SynergyAsset> getAssetMap() {
        return getAssetStore().getAssetMap();
    }

    protected SynergyAsset() {
    }

    @Override
    public String getId() {
        return this.id;
    }

    public IdMatch getExisting() {
        return this.existing;
    }

    public IdMatch getIncoming() {
        return this.incoming;
    }

    @Nullable
    public SynergyOutcome getEntity() {
        return this.entity;
    }

    @Nullable
    public SynergyOutcome getBlock() {
        return this.block;
    }

    static {
        CODEC = AssetBuilderCodec
                .builder(SynergyAsset.class, SynergyAsset::new, Codec.STRING,
                        (a, s) -> a.id = s,
                        a -> a.id,
                        (a, data) -> a.data = data,
                        a -> a.data)
                .appendInherited(new KeyedCodec<>("Existing", IdMatch.codec(StatusAsset.VALIDATOR_CACHE)),
                        (a, v) -> a.existing = v, a -> a.existing,
                        (a, p) -> a.existing = p.existing)
                .addValidator(Validators.nonNull())
                .addValidator(IdMatch.VALIDATOR)
                .documentation("Statuses already on the entity or block. The synergy fires when at least one matches")
                .add()
                .appendInherited(new KeyedCodec<>("Incoming", IdMatch.codec(ElementStageIndex.VALIDATOR_CACHE)),
                        (a, v) -> a.incoming = v, a -> a.incoming,
                        (a, p) -> a.incoming = p.incoming)
                .addValidator(Validators.nonNull())
                .addValidator(IdMatch.VALIDATOR)
                .documentation("Stage ids that trigger this synergy when they hit the existing status")
                .add()
                .appendInherited(new KeyedCodec<>("Entity", SynergyOutcome.CODEC),
                        (a, v) -> a.entity = v, a -> a.entity,
                        (a, p) -> a.entity = p.entity)
                .addValidator(SynergyOutcome.ENTITY_VALIDATOR)
                .documentation("Outcome when the status is on an entity, absent means the incoming stage applies normally")
                .add()
                .appendInherited(new KeyedCodec<>("Block", SynergyOutcome.CODEC),
                        (a, v) -> a.block = v, a -> a.block,
                        (a, p) -> a.block = p.block)
                .addValidator(SynergyOutcome.BLOCK_VALIDATOR)
                .documentation("Outcome when the status is on a block, absent means the incoming stage applies normally")
                .add()
                .build();
    }
}
