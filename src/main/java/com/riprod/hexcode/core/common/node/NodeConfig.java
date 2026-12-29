package com.riprod.hexcode.core.common.node;

import com.hypixel.hytale.assetstore.AssetExtraInfo;
import com.hypixel.hytale.assetstore.AssetKeyValidator;
import com.hypixel.hytale.assetstore.AssetRegistry;
import com.hypixel.hytale.assetstore.AssetStore;
import com.hypixel.hytale.assetstore.codec.AssetCodecMapCodec;
import com.hypixel.hytale.assetstore.codec.ContainedAssetCodec;
import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.assetstore.map.JsonAssetWithMap;
import com.hypixel.hytale.builtin.beam.asset.Beam;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.ValidatorCache;

public abstract class NodeConfig implements JsonAssetWithMap<String, DefaultAssetMap<String, NodeConfig>> {

    public static final AssetCodecMapCodec<String, NodeConfig> CODEC;
    public static final BuilderCodec<NodeConfig> BASE_CODEC;
    public static final Codec<String> CHILD_ASSET_CODEC;
    public static final ValidatorCache<String> VALIDATOR_CACHE;
    public static final ValidatorCache<String> LINK_BEAM_VALIDATOR =
            new ValidatorCache<>(new AssetKeyValidator<>(Beam::getAssetStore));
    private static AssetStore<String, NodeConfig, DefaultAssetMap<String, NodeConfig>> ASSET_STORE;

    protected AssetExtraInfo.Data data;
    protected String id;
    protected String linkBeam;
    protected float linkBeamScale = 0.05f;

    public static AssetStore<String, NodeConfig, DefaultAssetMap<String, NodeConfig>> getAssetStore() {
        if (ASSET_STORE == null) {
            ASSET_STORE = AssetRegistry.getAssetStore(NodeConfig.class);
        }
        return ASSET_STORE;
    }

    public static DefaultAssetMap<String, NodeConfig> getAssetMap() {
        return (DefaultAssetMap<String, NodeConfig>) getAssetStore().getAssetMap();
    }

    @Override
    public String getId() {
        return this.id;
    }

    public abstract NodeInterface handler();

    public String getLinkBeam() {
        return this.linkBeam;
    }

    public float getLinkBeamScale() {
        return this.linkBeamScale;
    }

    public int linkBeamIndex() {
        return this.linkBeam == null ? -1 : Beam.getAssetMap().getIndex(this.linkBeam);
    }

    static {
        CODEC = new AssetCodecMapCodec<>("Type", Codec.STRING,
                (a, s) -> a.id = s,
                a -> a.id,
                (a, data) -> a.data = data,
                a -> a.data);

        BASE_CODEC = BuilderCodec.abstractBuilder(NodeConfig.class)
                .appendInherited(new KeyedCodec<>("LinkBeam", Codec.STRING),
                        (a, v) -> a.linkBeam = v, a -> a.linkBeam,
                        (a, p) -> a.linkBeam = p.linkBeam)
                .addValidatorLate(() -> LINK_BEAM_VALIDATOR.getValidator().late())
                .add()
                .appendInherited(new KeyedCodec<>("LinkBeamScale", Codec.FLOAT),
                        (a, v) -> { if (v != null) a.linkBeamScale = v; }, a -> a.linkBeamScale,
                        (a, p) -> a.linkBeamScale = p.linkBeamScale)
                .add()
                .build();

        CHILD_ASSET_CODEC = new ContainedAssetCodec<>(NodeConfig.class, CODEC);
        VALIDATOR_CACHE = new ValidatorCache<>(new AssetKeyValidator<>(NodeConfig::getAssetStore));
    }
}
