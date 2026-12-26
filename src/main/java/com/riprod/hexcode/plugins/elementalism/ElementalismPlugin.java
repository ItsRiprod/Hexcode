package com.riprod.hexcode.plugins.elementalism;

import com.hypixel.hytale.assetstore.AssetRegistry;
import com.hypixel.hytale.assetstore.event.LoadedAssetsEvent;
import com.hypixel.hytale.assetstore.event.RemovedAssetsEvent;
import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.event.EventPriority;
import com.hypixel.hytale.server.core.asset.HytaleAssetStore;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.EntityEffect;
import com.hypixel.hytale.server.core.asset.type.fluid.Fluid;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.asset.type.model.config.ModelAsset;
import com.hypixel.hytale.server.core.asset.type.particle.config.ParticleSystem;
import com.hypixel.hytale.server.core.asset.type.soundevent.config.SoundEvent;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.Interaction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.RootInteraction;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.riprod.hexcode.api.event.CastEvent;
import com.riprod.hexcode.core.common.construct.registry.ConstructRegistry;
import com.riprod.hexcode.core.common.effects.registry.GlyphEffects;
import com.riprod.hexcode.core.common.execution.cast.HexComponentRegistry;
import com.riprod.hexcode.core.common.execution.config.HexConfigAsset;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.imbuement.asset.ImbuementProfileAsset;
import com.riprod.hexcode.plugins.elementalism.charge.ElementThreads;
import com.riprod.hexcode.plugins.elementalism.charge.ElementalComponent;
import com.riprod.hexcode.plugins.elementalism.composite.CompositeAsset;
import com.riprod.hexcode.plugins.elementalism.composite.CompositeIndex;
import com.riprod.hexcode.plugins.elementalism.element.ElementAsset;
import com.riprod.hexcode.plugins.elementalism.element.ElementTierIndex;
import com.riprod.hexcode.plugins.elementalism.element.efficiency.AsymptoticBranchEfficiency;
import com.riprod.hexcode.plugins.elementalism.element.efficiency.BranchEfficiency;
import com.riprod.hexcode.plugins.elementalism.elements.fire.ExplosionTier;
import com.riprod.hexcode.plugins.elementalism.elements.fire.FireElement;
import com.riprod.hexcode.plugins.elementalism.elements.fire.IgniteTier;
import com.riprod.hexcode.plugins.elementalism.elements.fire.ScorchTier;
import com.riprod.hexcode.plugins.elementalism.elements.voidElement.ConvergeTier;
import com.riprod.hexcode.plugins.elementalism.elements.voidElement.RendTier;
import com.riprod.hexcode.plugins.elementalism.elements.voidElement.UnravelTier;
import com.riprod.hexcode.plugins.elementalism.elements.water.DouseTier;
import com.riprod.hexcode.plugins.elementalism.elements.water.GeyserTier;
import com.riprod.hexcode.plugins.elementalism.elements.water.TidalWaveTier;
import com.riprod.hexcode.plugins.elementalism.elements.water.WaterElement;
import com.riprod.hexcode.plugins.elementalism.glyphs.bolt.BoltGlyph;
import com.riprod.hexcode.plugins.elementalism.glyphs.catalyst.CatalystGlyph;
import com.riprod.hexcode.plugins.elementalism.glyphs.drown.DrownGlyph;
import com.riprod.hexcode.plugins.elementalism.glyphs.electrocute.ElectrocuteConstructHandler;
import com.riprod.hexcode.plugins.elementalism.glyphs.electrocute.ElectrocuteGlyph;
import com.riprod.hexcode.plugins.elementalism.glyphs.fortify.FortifyGlyph;
import com.riprod.hexcode.plugins.elementalism.glyphs.fortify.components.FortifyWardComponent;
import com.riprod.hexcode.plugins.elementalism.glyphs.fortify.handlers.FortifyConstructHandler;
import com.riprod.hexcode.plugins.elementalism.glyphs.fortify.systems.FortifyWardDamageSystem;
import com.riprod.hexcode.plugins.elementalism.glyphs.freeze.FreezeConstructHandler;
import com.riprod.hexcode.plugins.elementalism.glyphs.freeze.FreezeGlyph;
import com.riprod.hexcode.plugins.elementalism.glyphs.healthsurge.HealthSurgeGlyph;
import com.riprod.hexcode.plugins.elementalism.glyphs.ignite.IgniteConstructHandler;
import com.riprod.hexcode.plugins.elementalism.glyphs.ignite.IgniteGlyph;
import com.riprod.hexcode.plugins.elementalism.glyphs.rebreathing.RebreathingConstructHandler;
import com.riprod.hexcode.plugins.elementalism.glyphs.rebreathing.RebreathingGlyph;
import com.riprod.hexcode.plugins.elementalism.glyphs.scorch.ScorchGlyph;
import com.riprod.hexcode.plugins.elementalism.glyphs.snap.SnapGlyph;
import com.riprod.hexcode.plugins.elementalism.status.StatusAsset;
import com.riprod.hexcode.plugins.elementalism.status.block.BlockStatusSection;
import com.riprod.hexcode.plugins.elementalism.status.block.BlockStatusSystem;
import com.riprod.hexcode.plugins.elementalism.tier.ElementalTier;

public class ElementalismPlugin {

    public static void setup(JavaPlugin plugin) {
        registerCastComponents();
        registerGlyphs();
        registerConstructs();
        registerElements();
        registerAssets();
        registerListeners(plugin);
        registerAppliedState(plugin);
        plugin.getLogger().atFine().log("Hexcode %s sub-plugin v%s initializing...",
                "Elementalism", plugin.getManifest().getVersion().toString());
    }

    private static void registerCastComponents() {
        HexComponentRegistry.requireLoaded(ElementalComponent.TYPE, ElementThreads.TYPE);
    }

    private static void registerGlyphs() {
        GlyphAsset.register(CatalystGlyph.class, CatalystGlyph.TYPE, CatalystGlyph::new);
        GlyphAsset.register(BoltGlyph.class, BoltGlyph.TYPE, BoltGlyph.CODEC);
        GlyphAsset.register(DrownGlyph.class, DrownGlyph.TYPE, DrownGlyph.CODEC);
        GlyphAsset.register(ElectrocuteGlyph.class, ElectrocuteGlyph.TYPE, ElectrocuteGlyph.CODEC);
        GlyphAsset.register(FortifyGlyph.class, FortifyGlyph.TYPE, FortifyGlyph.CODEC);
        GlyphAsset.register(FreezeGlyph.class, FreezeGlyph.TYPE, FreezeGlyph.CODEC);
        GlyphAsset.register(HealthSurgeGlyph.class, HealthSurgeGlyph.TYPE, HealthSurgeGlyph.CODEC);
        GlyphAsset.register(IgniteGlyph.class, IgniteGlyph.TYPE, IgniteGlyph.CODEC);
        GlyphAsset.register(RebreathingGlyph.class, RebreathingGlyph.TYPE, RebreathingGlyph.CODEC);
        GlyphAsset.register(ScorchGlyph.class, ScorchGlyph.TYPE, ScorchGlyph.CODEC);
        GlyphAsset.register(SnapGlyph.class, SnapGlyph.TYPE, SnapGlyph.CODEC);
    }

    private static void registerConstructs() {
        ConstructRegistry.register(ElectrocuteGlyph.TYPE, new ElectrocuteConstructHandler());
        ConstructRegistry.register(FortifyGlyph.TYPE, new FortifyConstructHandler());
        ConstructRegistry.register(FreezeGlyph.TYPE, new FreezeConstructHandler());
        ConstructRegistry.register(IgniteGlyph.TYPE, new IgniteConstructHandler());
        ConstructRegistry.register(RebreathingGlyph.TYPE, new RebreathingConstructHandler());
    }

    private static void registerElements() {
        BranchEfficiency.CODEC.register(AsymptoticBranchEfficiency.TYPE, AsymptoticBranchEfficiency.class,
                AsymptoticBranchEfficiency.CODEC);
        // fire
        ElementAsset.CODEC.register(FireElement.TYPE, FireElement.class, FireElement.CODEC);
        ElementalTier.CODEC.register(IgniteTier.TYPE, IgniteTier.class, IgniteTier.CODEC);
        ElementalTier.CODEC.register(ScorchTier.TYPE, ScorchTier.class, ScorchTier.CODEC);
        ElementalTier.CODEC.register(ExplosionTier.TYPE, ExplosionTier.class, ExplosionTier.CODEC);
        // water
        ElementAsset.CODEC.register(WaterElement.TYPE, WaterElement.class, WaterElement.CODEC);
        ElementalTier.CODEC.register(DouseTier.TYPE, DouseTier.class, DouseTier.CODEC);
        ElementalTier.CODEC.register(GeyserTier.TYPE, GeyserTier.class, GeyserTier.CODEC);
        ElementalTier.CODEC.register(TidalWaveTier.TYPE, TidalWaveTier.class, TidalWaveTier.CODEC);

        // void
        ElementalTier.CODEC.register(RendTier.TYPE, RendTier.class, RendTier.CODEC);
        ElementalTier.CODEC.register(UnravelTier.TYPE, UnravelTier.class, UnravelTier.CODEC);
        ElementalTier.CODEC.register(ConvergeTier.TYPE, ConvergeTier.class, ConvergeTier.CODEC);
    }

    private static void registerAssets() {
        AssetRegistry.register(
                HytaleAssetStore
                        .builder(StatusAsset.class, new DefaultAssetMap<>())
                        .setPath("Hexcode/Elementalism/Status")
                        .setCodec(StatusAsset.CODEC)
                        .setKeyFunction(StatusAsset::getId)
                        .loadsAfter(EntityEffect.class, ParticleSystem.class, SoundEvent.class,
                                GlyphEffects.class)
                        .build());
        AssetRegistry.register(
                HytaleAssetStore
                        .builder(ElementAsset.class, new DefaultAssetMap<>())
                        .setPath("Hexcode/Elementalism/Element")
                        .setCodec(ElementAsset.CODEC)
                        .setKeyFunction(ElementAsset::getId)
                        .loadsAfter(StatusAsset.class, ModelAsset.class, ParticleSystem.class,
                                SoundEvent.class,
                                Fluid.class, DamageCause.class, GlyphEffects.class)
                        .loadsBefore(Interaction.class, RootInteraction.class, Item.class,
                                HexConfigAsset.class,
                                ImbuementProfileAsset.class)
                        .build());
        AssetRegistry.register(
                HytaleAssetStore
                        .builder(CompositeAsset.class, new DefaultAssetMap<>())
                        .setPath("Hexcode/Elementalism/Composite")
                        .setCodec(CompositeAsset.CODEC)
                        .setKeyFunction(CompositeAsset::getId)
                        .loadsAfter(ElementAsset.class, StatusAsset.class, ParticleSystem.class,
                                SoundEvent.class,
                                GlyphEffects.class)
                        .build());
    }

    private static void registerListeners(JavaPlugin plugin) {
        var events = plugin.getEventRegistry();
        events.register(LoadedAssetsEvent.class, ElementAsset.class, ElementTierIndex::onLoaded);
        events.register(RemovedAssetsEvent.class, ElementAsset.class, ElementTierIndex::onRemoved);
        events.register(LoadedAssetsEvent.class, CompositeAsset.class, CompositeIndex::onLoaded);
        events.register(RemovedAssetsEvent.class, CompositeAsset.class, CompositeIndex::onRemoved);
        CastEvent.register(events, EventPriority.LATE.getValue(), ElementalComponent::onCast);
    }

    private static void registerAppliedState(JavaPlugin plugin) {
        var chunkStoreRegistry = plugin.getChunkStoreRegistry();
        var blockStatusSectionType = chunkStoreRegistry
                .registerComponent(BlockStatusSection.class, BlockStatusSection::new);
        BlockStatusSection.setComponentType(blockStatusSectionType);
        chunkStoreRegistry.registerSystem(new BlockStatusSystem(blockStatusSectionType));

        var entityStoreRegistry = plugin.getEntityStoreRegistry();
        FortifyWardComponent.setComponentType(
                entityStoreRegistry.registerComponent(FortifyWardComponent.class, FortifyWardComponent::new));
        entityStoreRegistry.registerSystem(new FortifyWardDamageSystem());
    }
}
