package com.riprod.hexcode.plugins.elementalism.components.assets;

import javax.annotation.Nullable;

import com.hypixel.hytale.assetstore.AssetExtraInfo;
import com.hypixel.hytale.assetstore.AssetKeyValidator;
import com.hypixel.hytale.assetstore.AssetRegistry;
import com.hypixel.hytale.assetstore.AssetStore;
import com.hypixel.hytale.assetstore.codec.AssetBuilderCodec;
import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.assetstore.map.JsonAssetWithMap;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.validation.ValidatorCache;
import com.hypixel.hytale.codec.validation.Validators;
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.core.common.effects.registry.GlyphEffects;
import com.riprod.hexcode.plugins.elementalism.charges.ElementalStage;
import com.riprod.hexcode.plugins.elementalism.charges.charging.ChargeInput;
import com.riprod.hexcode.plugins.elementalism.charges.charging.ChargeMethod;

public class ElementAsset implements JsonAssetWithMap<String, DefaultAssetMap<String, ElementAsset>> {
    public static final AssetBuilderCodec<String, ElementAsset> CODEC;
    public static final ValidatorCache<String> VALIDATOR_CACHE;
    private static AssetStore<String, ElementAsset, DefaultAssetMap<String, ElementAsset>> ASSET_STORE;

    protected AssetExtraInfo.Data data;
    protected String id;
    protected String name;
    protected String description;
    protected String lore;
    protected float reclaimEfficiency = 1.0f;
    protected float drainPerSecond;
    protected boolean collapse = false;
    protected ElementStages stages = ElementStages.EMPTY;
    protected String effectsId;
    protected ChargeMethod chargeRate;
    @Nullable protected ChargeMethod branchEfficiency;

    public static AssetStore<String, ElementAsset, DefaultAssetMap<String, ElementAsset>> getAssetStore() {
        if (ASSET_STORE == null) {
            ASSET_STORE = AssetRegistry.getAssetStore(ElementAsset.class);
        }
        return ASSET_STORE;
    }

    public static DefaultAssetMap<String, ElementAsset> getAssetMap() {
        return getAssetStore().getAssetMap();
    }

    protected ElementAsset() {
    }

    public ChargeMethod getChargeRate() {
        return this.chargeRate;
    }

    public float efficiency(ChargeInput input) {
        return this.branchEfficiency != null
                ? this.branchEfficiency.rate(this.branchEfficiency.measure(input))
                : 1.0f;
    }

    @Override
    public final String getId() {
        return this.id;
    }

    @Nullable
    public String getName() {
        return this.name;
    }

    @Nullable
    public String getDescription() {
        return this.description;
    }

    @Nullable
    public String getLore() {
        return this.lore;
    }

    public float getReclaimEfficiency() {
        return this.reclaimEfficiency;
    }

    public float getDrainPerSecond() {
        return this.drainPerSecond;
    }

    public boolean collapses() {
        return this.collapse;
    }

    public ElementStages getStages() {
        return this.stages;
    }

    @Nullable
    public GlyphEffects getEffects() {
        return this.effectsId != null ? GlyphEffects.getAssetMap().getAsset(this.effectsId) : null;
    }

    @Nullable
    public ElementalStage vesselStage(float charge) {
        var reached = this.stages.stageFor(charge);
        return reached != null ? reached.stage() : null;
    }

    public GlyphEffects vessel(@Nullable ElementalStage stage) {
        var element = getEffects();
        var vessel = (element != null ? element.clone() : GlyphEffects.empty())
                .compose(stage != null ? stage.getEffects() : null);
        return vessel.put(EffectSlot.Hit, element != null ? element.get(EffectSlot.Hit) : null);
    }

    static {
        CODEC = AssetBuilderCodec
                .builder(ElementAsset.class, ElementAsset::new, Codec.STRING,
                        (a, s) -> a.id = s,
                        a -> a.id,
                        (a, data) -> a.data = data,
                        a -> a.data)
                .appendInherited(new KeyedCodec<>("Name", Codec.STRING),
                        (a, v) -> a.name = v, a -> a.name,
                        (a, p) -> a.name = p.name)
                .documentation("Translation key for the element name")
                .add()
                .appendInherited(new KeyedCodec<>("Description", Codec.STRING),
                        (a, v) -> a.description = v, a -> a.description,
                        (a, p) -> a.description = p.description)
                .documentation("Translation key for the element description")
                .add()
                .appendInherited(new KeyedCodec<>("Lore", Codec.STRING),
                        (a, v) -> a.lore = v, a -> a.lore,
                        (a, p) -> a.lore = p.lore)
                .documentation("Translation key for the in-world lore of the element")
                .add()
                .<Float>appendInherited(new KeyedCodec<>("ReclaimEfficiency", Codec.FLOAT),
                        (a, v) -> a.reclaimEfficiency = v, a -> a.reclaimEfficiency,
                        (a, p) -> a.reclaimEfficiency = p.reclaimEfficiency)
                .addValidator(Validators.range(0.0f, 1.0f))
                .documentation("Multiplier on charge reclaimed past the last stage reached")
                .add()
                .<Float>appendInherited(new KeyedCodec<>("DrainPerSecond", Codec.FLOAT),
                        (a, v) -> a.drainPerSecond = v, a -> a.drainPerSecond,
                        (a, p) -> a.drainPerSecond = p.drainPerSecond)
                .addValidator(Validators.min(0.0f))
                .documentation("Volatility each branch spends per second while a construct charges this element")
                .add()
                .appendInherited(new KeyedCodec<>("Collapse", Codec.BOOLEAN),
                        (a, v) -> a.collapse = v, a -> a.collapse,
                        (a, p) -> a.collapse = p.collapse)
                .documentation("When a stage of this element lands, every other branch of the cast at the same stage ends and loses its charge of it")
                .add()
                .appendInherited(new KeyedCodec<>("Stages", ElementStages.CODEC),
                        (a, v) -> a.stages = v, a -> a.stages,
                        (a, p) -> a.stages = p.stages)
                .addValidator(ElementStages.VALIDATOR)
                .documentation("Stages keyed by the charge threshold at which each is reached")
                .add()
                .appendInherited(new KeyedCodec<>("ChargeRate", ChargeMethod.CODEC),
                        (a, v) -> a.chargeRate = v, a -> a.chargeRate,
                        (a, p) -> a.chargeRate = p.chargeRate)
                .addValidator(Validators.nonNull())
                .documentation("How fast the element charges, per second, while a construct holds the spell")
                .add()
                .appendInherited(new KeyedCodec<>("BranchEfficiency", ChargeMethod.CODEC),
                        (a, v) -> a.branchEfficiency = v, a -> a.branchEfficiency,
                        (a, p) -> a.branchEfficiency = p.branchEfficiency)
                .documentation("Multiplier on the charge rate, usually by the live branches charging this element. Absent leaves the rate unscaled")
                .add()
                .appendInherited(new KeyedCodec<>("Effects", GlyphEffects.CHILD_ASSET_CODEC),
                        (a, v) -> a.effectsId = v, a -> a.effectsId,
                        (a, p) -> a.effectsId = p.effectsId)
                .addValidatorLate(() -> GlyphEffects.VALIDATOR_CACHE.getValidator().late())
                .documentation("Effects the element overrides its host with; Hit is the element striking")
                .add()
                .build();
        VALIDATOR_CACHE = new ValidatorCache<>(new AssetKeyValidator<>(ElementAsset::getAssetStore));
    }
}
