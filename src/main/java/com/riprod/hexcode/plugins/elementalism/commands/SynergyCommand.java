package com.riprod.hexcode.plugins.elementalism.commands;

import javax.annotation.Nonnull;

import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.OptionalArg;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.arguments.types.AssetArgumentType;
import com.hypixel.hytale.server.core.command.system.arguments.types.SingleArgumentType;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.TargetUtil;
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.plugins.elementalism.components.assets.ElementStageIndex;
import com.riprod.hexcode.plugins.elementalism.synergies.SynergyAsset;
import com.riprod.hexcode.plugins.elementalism.utils.SynergyUtils;

public class SynergyCommand extends AbstractPlayerCommand {
    private static final double BLOCK_REACH = 30.0;

    private static final SingleArgumentType<SynergyAsset> SYNERGY_ASSET =
            new AssetArgumentType<SynergyAsset, DefaultAssetMap<String, SynergyAsset>>(
                    "Synergy", SynergyAsset.class, "<synergyId>");

    @Nonnull
    private final RequiredArg<SynergyAsset> synergyArg =
            this.withRequiredArg("synergyId", "synergy whose effects to play", SYNERGY_ASSET);

    @Nonnull
    private final OptionalArg<String> stageArg =
            this.withOptionalArg("stage", "incoming stage id, defaults to the first in Incoming.Only and is required with Incoming.Except", ArgTypes.STRING);

    public SynergyCommand() {
        super("synergy", "play a synergy's effects on the entity or block you are looking at");
        this.setPermissionGroups(HytalePermissionsProvider.GROUP_ADMIN);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
            @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
        var synergy = this.synergyArg.get(context);
        var named = synergy.getIncoming().getOnly();
        if (!this.stageArg.provided(context) && named.isEmpty()) {
            context.sendMessage(Message.raw("Synergy '" + synergy.getId() + "' triggers on " + synergy.getIncoming()
                    + ", pick a stage with --stage"));
            return;
        }
        var stageId = this.stageArg.provided(context) ? this.stageArg.get(context) : named.getFirst();
        var stage = ElementStageIndex.getStage(stageId);
        if (stage == null) {
            context.sendMessage(Message.raw("No loaded stage '" + stageId + "'"));
            return;
        }
        if (!synergy.getIncoming().accepts(stage.getId())) {
            context.sendMessage(Message.raw("Synergy '" + synergy.getId() + "' does not trigger on stage '"
                    + stage.getId() + "'"));
            return;
        }

        var entity = TargetUtil.getTargetEntity(ref, store);
        var isEntity = entity != null && entity.isValid();
        var block = isEntity ? null : TargetUtil.getTargetBlock(ref, BLOCK_REACH, store);
        var position = isEntity ? EffectsUtils.entityCenter(entity, store)
                : block != null ? EffectsUtils.blockCenter(block) : null;
        if (position == null) {
            context.sendMessage(Message.raw("Look at an entity or block"));
            return;
        }
        var outcome = isEntity ? synergy.getEntity() : synergy.getBlock();
        if (outcome == null) {
            context.sendMessage(Message.raw("Synergy '" + synergy.getId() + "' has no "
                    + (isEntity ? "Entity" : "Block") + " outcome"));
            return;
        }

        var result = SynergyUtils.preview(synergy, outcome);
        EffectsUtils.render(isEntity ? EffectSlot.Entity : EffectSlot.Block, result.landing(stage), position, null,
                1.0f, null, store);
        context.sendMessage(Message.raw("Played '" + synergy.getId() + "' (" + synergy.getExisting() + " + "
                + stage.getId() + "), incoming " + (result.incomingApplies() ? "applies" : "is consumed")));
    }
}
