package com.riprod.hexcode.core.common.glyphs.plugin;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.hypixel.hytale.assetstore.AssetExtraInfo;
import com.hypixel.hytale.assetstore.AssetRegistry;
import com.hypixel.hytale.assetstore.AssetStore;
import com.hypixel.hytale.assetstore.codec.AssetCodecMapCodec;
import com.hypixel.hytale.assetstore.codec.ContainedAssetCodec;
import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.assetstore.map.JsonAssetWithMap;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.variables.HexVar;

public abstract class GlyphPlugin implements JsonAssetWithMap<String, DefaultAssetMap<String, GlyphPlugin>> {
    public static final AssetCodecMapCodec<String, GlyphPlugin> CODEC = new AssetCodecMapCodec<>("Type",
            Codec.STRING,
            (a, s) -> a.id = s,
            a -> a.id,
            (a, data) -> a.data = data,
            a -> a.data);
    public static final BuilderCodec<GlyphPlugin> ABSTRACT_CODEC = BuilderCodec.abstractBuilder(GlyphPlugin.class)
            .appendInherited(new KeyedCodec<>("IsEnabled", Codec.BOOLEAN),
                    (a, v) -> a.isEnabled = v, a -> a.isEnabled,
                    (a, p) -> a.isEnabled = p.isEnabled)
            .documentation("Whether the plugin runs on the glyphs that list it")
            .add()
            .build();
    public static final Codec<String[]> CHILD_ASSET_CODEC_ARRAY = new ArrayCodec<>(
            new ContainedAssetCodec<>(GlyphPlugin.class, CODEC), String[]::new);
    private static AssetStore<String, GlyphPlugin, DefaultAssetMap<String, GlyphPlugin>> ASSET_STORE;

    protected AssetExtraInfo.Data data;
    protected String id;
    protected boolean isEnabled = true;

    public static AssetStore<String, GlyphPlugin, DefaultAssetMap<String, GlyphPlugin>> getAssetStore() {
        if (ASSET_STORE == null) {
            ASSET_STORE = AssetRegistry.getAssetStore(GlyphPlugin.class);
        }
        return ASSET_STORE;
    }

    public static DefaultAssetMap<String, GlyphPlugin> getAssetMap() {
        return (DefaultAssetMap<String, GlyphPlugin>) getAssetStore().getAssetMap();
    }

    public static <T extends GlyphPlugin> void register(Class<T> plugin, @Nonnull String type,
            BuilderCodec<T> pluginCodec) {
        CODEC.register(type, plugin, pluginCodec);
    }

    @Override
    public String getId() {
        return this.id;
    }

    public boolean isEnabled() {
        return this.isEnabled;
    }

    public boolean applies(Glyph glyph, HexContext hexContext) {
        return true;
    }

    public float volatilityCost(Glyph glyph, HexContext hexContext, float cost) {
        return cost;
    }

    public void onExecute(Glyph glyph, HexContext hexContext, GlyphPluginState state) {
    }

    @Nullable
    public HexVar onRead(Glyph glyph, HexContext hexContext) {
        return null;
    }

    public float manaCost(Glyph glyph, float cost) {
        return cost;
    }
}
