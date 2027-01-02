package com.riprod.hexcode.plugins.elementalism;

import com.hypixel.hytale.assetstore.AssetRegistry;
import com.hypixel.hytale.assetstore.event.LoadedAssetsEvent;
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
import com.riprod.hexcode.plugins.elementalism.charges.ElementalStage;
import com.riprod.hexcode.plugins.elementalism.charges.StageBlock;
import com.riprod.hexcode.plugins.elementalism.charges.charging.ChargeMethod;
import com.riprod.hexcode.plugins.elementalism.charges.charging.methods.ActiveTimeMethod;
import com.riprod.hexcode.plugins.elementalism.charges.charging.methods.HostSpeedMethod;
import com.riprod.hexcode.plugins.elementalism.charges.charging.methods.LiveBranchesMethod;
import com.riprod.hexcode.plugins.elementalism.charges.common.blast.BlastStage;
import com.riprod.hexcode.plugins.elementalism.charges.common.breaking.BreakBlock;
import com.riprod.hexcode.plugins.elementalism.charges.common.grow.GrowBlock;
import com.riprod.hexcode.plugins.elementalism.charges.common.status.StatusStage;
import com.riprod.hexcode.plugins.elementalism.charges.common.strike.StrikeStage;
import com.riprod.hexcode.plugins.elementalism.charges.fire.light.LightBlock;
import com.riprod.hexcode.plugins.elementalism.charges.ice.frost.FrostBlock;
import com.riprod.hexcode.plugins.elementalism.charges.life.heal.HealStage;
import com.riprod.hexcode.plugins.elementalism.charges.life.livinghost.LivingHostMethod;
import com.riprod.hexcode.plugins.elementalism.charges.life.repair.RepairBlock;
import com.riprod.hexcode.plugins.elementalism.charges.lightning.chain.ChainStage;
import com.riprod.hexcode.plugins.elementalism.charges.lightning.use.UseBlock;
import com.riprod.hexcode.plugins.elementalism.charges.voidness.vortex.VortexStage;
import com.riprod.hexcode.plugins.elementalism.charges.voidness.vortex.components.VortexComponent;
import com.riprod.hexcode.plugins.elementalism.charges.voidness.vortex.systems.VortexSystem;
import com.riprod.hexcode.plugins.elementalism.charges.water.hostfall.HostFallMethod;
import com.riprod.hexcode.plugins.elementalism.charges.water.soak.SoakBlock;
import com.riprod.hexcode.plugins.elementalism.components.assets.ElementAsset;
import com.riprod.hexcode.plugins.elementalism.components.assets.ElementStageIndex;
import com.riprod.hexcode.plugins.elementalism.components.assets.StatusAsset;
import com.riprod.hexcode.plugins.elementalism.components.blocks.BlockStatusSection;
import com.riprod.hexcode.plugins.elementalism.components.hexes.ElementThreads;
import com.riprod.hexcode.plugins.elementalism.components.hexes.ElementalComponent;
import com.riprod.hexcode.plugins.elementalism.glyphs.bolt.BoltGlyph;
import com.riprod.hexcode.plugins.elementalism.glyphs.catalyst.CatalystGlyph;
import com.riprod.hexcode.plugins.elementalism.glyphs.converge.ConvergeGlyph;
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
import com.riprod.hexcode.plugins.elementalism.synergies.SynergyAsset;
import com.riprod.hexcode.plugins.elementalism.synergies.actions.SynergyActions;
import com.riprod.hexcode.plugins.elementalism.synergies.common.ApplyStatusAction;
import com.riprod.hexcode.plugins.elementalism.synergies.fire.geyser.KnockbackAction;
import com.riprod.hexcode.plugins.elementalism.synergies.voidness.loosen.BlockToItemAction;
import com.riprod.hexcode.plugins.elementalism.systems.BlockStatusSystem;
import com.riprod.hexcode.plugins.elementalism.systems.StageDamageSystem;
import com.riprod.hexcode.plugins.elementalism.systems.ThawingBlockMoveSystem;

public class ElementalismPlugin {

    public static void setup(JavaPlugin plugin) {
        registerCastComponents();
        registerGlyphs();
        registerConstructs();
        registerChargeMethods();
        registerStages();
        registerStageBlocks();
        registerSynergyActions();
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
        GlyphAsset.register(ConvergeGlyph.class, ConvergeGlyph.TYPE, ConvergeGlyph.CODEC);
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

    private static void registerChargeMethods() {
        ChargeMethod.CODEC.register(ActiveTimeMethod.TYPE, ActiveTimeMethod.class, ActiveTimeMethod.CODEC);
        ChargeMethod.CODEC.register(LiveBranchesMethod.TYPE, LiveBranchesMethod.class, LiveBranchesMethod.CODEC);
        ChargeMethod.CODEC.register(HostFallMethod.TYPE, HostFallMethod.class, HostFallMethod.CODEC);
        ChargeMethod.CODEC.register(HostSpeedMethod.TYPE, HostSpeedMethod.class, HostSpeedMethod.CODEC);
        ChargeMethod.CODEC.register(LivingHostMethod.TYPE, LivingHostMethod.class, LivingHostMethod.CODEC);
    }

    private static void registerStages() {
        ElementalStage.CODEC.register(StatusStage.TYPE, StatusStage.class, StatusStage.CODEC);
        ElementalStage.CODEC.register(StrikeStage.TYPE, StrikeStage.class, StrikeStage.CODEC);
        ElementalStage.CODEC.register(HealStage.TYPE, HealStage.class, HealStage.CODEC);
        ElementalStage.CODEC.register(ChainStage.TYPE, ChainStage.class, ChainStage.CODEC);
        ElementalStage.CODEC.register(BlastStage.TYPE, BlastStage.class, BlastStage.CODEC);
        ElementalStage.CODEC.register(VortexStage.TYPE, VortexStage.class, VortexStage.CODEC);
    }

    private static void registerStageBlocks() {
        StageBlock.CODEC.register(BreakBlock.TYPE, BreakBlock.class, BreakBlock.CODEC);
        StageBlock.CODEC.register(RepairBlock.TYPE, RepairBlock.class, RepairBlock.CODEC);
        StageBlock.CODEC.register(UseBlock.TYPE, UseBlock.class, UseBlock.CODEC);
        StageBlock.CODEC.register(LightBlock.TYPE, LightBlock.class, LightBlock.CODEC);
        StageBlock.CODEC.register(SoakBlock.TYPE, SoakBlock.class, SoakBlock.CODEC);
        StageBlock.CODEC.register(GrowBlock.TYPE, GrowBlock.class, GrowBlock.CODEC);
        StageBlock.CODEC.register(FrostBlock.TYPE, FrostBlock.class, FrostBlock.CODEC);
    }

    private static void registerSynergyActions() {
        SynergyActions.CODEC.register(ApplyStatusAction.TYPE, ApplyStatusAction.class, ApplyStatusAction.CODEC);
        SynergyActions.CODEC.register(KnockbackAction.TYPE, KnockbackAction.class, KnockbackAction.CODEC);
        SynergyActions.CODEC.register(BlockToItemAction.TYPE, BlockToItemAction.class, BlockToItemAction.CODEC);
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
                        .builder(SynergyAsset.class, new DefaultAssetMap<>())
                        .setPath("Hexcode/Elementalism/Synergies")
                        .setCodec(SynergyAsset.CODEC)
                        .setKeyFunction(SynergyAsset::getId)
                        .loadsAfter(ElementAsset.class, StatusAsset.class, ParticleSystem.class,
                                SoundEvent.class,
                                GlyphEffects.class)
                        .build());
    }

    private static void registerListeners(JavaPlugin plugin) {
        var events = plugin.getEventRegistry();
        events.register(LoadedAssetsEvent.class, ElementAsset.class, ElementStageIndex::onLoaded);
        CastEvent.register(events, EventPriority.LATE.getValue(), ElementalComponent::onCast);
    }

    private static void registerAppliedState(JavaPlugin plugin) {
        var chunkStoreRegistry = plugin.getChunkStoreRegistry();
        var blockStatusSectionType = chunkStoreRegistry
                .registerComponent(BlockStatusSection.class, "Hexcode_BlockStatus", BlockStatusSection.CODEC);
        BlockStatusSection.setComponentType(blockStatusSectionType);
        chunkStoreRegistry.registerSystem(new BlockStatusSystem(blockStatusSectionType));

        var entityStoreRegistry = plugin.getEntityStoreRegistry();
        FortifyWardComponent.setComponentType(
                entityStoreRegistry.registerComponent(FortifyWardComponent.class, FortifyWardComponent::new));
        VortexComponent.setComponentType(
                entityStoreRegistry.registerComponent(VortexComponent.class, VortexComponent::new));
        entityStoreRegistry.registerSystem(new FortifyWardDamageSystem());
        entityStoreRegistry.registerSystem(new VortexSystem());
        entityStoreRegistry.registerSystem(new StageDamageSystem());
        entityStoreRegistry.registerSystem(new ThawingBlockMoveSystem());
    }
}
