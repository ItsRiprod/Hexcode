package com.riprod.hexcode.plugins.elementalism.components.assets;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import javax.annotation.Nullable;

import com.hypixel.hytale.assetstore.event.LoadedAssetsEvent;
import com.hypixel.hytale.assetstore.map.CaseInsensitiveHashStrategy;
import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.codec.schema.SchemaContext;
import com.hypixel.hytale.codec.schema.config.Schema;
import com.hypixel.hytale.codec.validation.ValidationResults;
import com.hypixel.hytale.codec.validation.Validator;
import com.hypixel.hytale.codec.validation.ValidatorCache;
import com.hypixel.hytale.logger.HytaleLogger;
import com.riprod.hexcode.plugins.elementalism.charges.ElementalStage;
import com.riprod.hexcode.utils.LogScopes;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenCustomHashMap;

public final class ElementStageIndex {
    private static final HytaleLogger LOGGER = HytaleLogger.get(LogScopes.ELEMENT);

    public static final ValidatorCache<String> VALIDATOR_CACHE = new ValidatorCache<>(new StageIdValidator());

    private ElementStageIndex() {
    }

    public static boolean contains(String stageId) {
        return getElement(stageId) != null;
    }

    @Nullable
    public static ElementAsset getElement(String stageId) {
        for (var element : ElementAsset.getAssetMap().getAssetMap().values()) {
            if (element.getStages().byId(stageId) != null) {
                return element;
            }
        }
        return null;
    }

    @Nullable
    public static ElementalStage getStage(String stageId) {
        var element = getElement(stageId);
        return element != null ? element.getStages().byId(stageId) : null;
    }

    public static void onLoaded(LoadedAssetsEvent<String, ElementAsset, DefaultAssetMap<String, ElementAsset>> event) {
        var rejected = conflicting(event.getLoadedAssets().keySet());
        if (!rejected.isEmpty()) {
            ElementAsset.getAssetStore().removeAssets(rejected);
        }
    }

    private static List<String> conflicting(Set<String> loaded) {
        var settled = new TreeMap<String, ElementAsset>(String.CASE_INSENSITIVE_ORDER);
        var incoming = new TreeMap<String, ElementAsset>(String.CASE_INSENSITIVE_ORDER);
        for (var element : ElementAsset.getAssetMap().getAssetMap().values()) {
            (loaded.contains(element.getId()) ? incoming : settled).put(element.getId(), element);
        }

        var claims = new Object2ObjectOpenCustomHashMap<String, String>(CaseInsensitiveHashStrategy.getInstance());
        var rejected = new ArrayList<String>();
        for (var element : settled.values()) {
            claim(element, claims, rejected);
        }
        for (var element : incoming.values()) {
            claim(element, claims, rejected);
        }
        return rejected;
    }

    private static void claim(ElementAsset element, Map<String, String> claims, List<String> rejected) {
        var entries = element.getStages().entries();
        for (var entry : entries) {
            var owner = claims.get(entry.stage().getId());
            if (owner != null) {
                LOGGER.atSevere().log("Rejected element '%s': stage Id '%s' is already used by element '%s'",
                        element.getId(), entry.stage().getId(), owner);
                rejected.add(element.getId());
                return;
            }
        }
        for (var entry : entries) {
            claims.put(entry.stage().getId(), element.getId());
        }
    }

    private static final class StageIdValidator implements Validator<String> {
        @Override
        public void accept(String stageId, ValidationResults results) {
            if (stageId != null && !contains(stageId)) {
                results.fail("Stage '" + stageId + "' doesn't exist on any loaded element");
            }
        }

        @Override
        public void updateSchema(SchemaContext context, Schema target) {
        }
    }
}
