package com.riprod.hexcode.core.common.pedestal.utils;

import org.joml.Vector3d;
import org.joml.Vector3i;

import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.protocol.SoundCategory;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.SoundUtil;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.pedestal.component.PedestalBlockComponent;
import com.riprod.hexcode.utils.BlockAccess;

public class PedestalBlockUtil {

    public static void changeBlockState(World world, Vector3i pos, String stateName) {
        BlockType blockType = BlockAccess.blockType(world, pos);
        if (blockType == null || blockType.isUnknown()) {
            return;
        }

        var previousId = blockType.getId();
        String baseKey = blockType.getDefaultStateKey();
        if (baseKey != null) {
            BlockType baseType = BlockType.getAssetMap().getAsset(baseKey);
            if (baseType != null) {
                blockType = baseType;
            }
        }

        BlockAccess.setInteractionState(world, pos, blockType, stateName);

        var newType = BlockAccess.blockType(world, pos);
        if (newType != null && !newType.getId().equals(previousId)) {
            SoundUtil.playSoundEvent3d(newType.getInteractionSoundEventIndex(), SoundCategory.SFX,
                    pos.x + 0.5, pos.y + 0.5, pos.z + 0.5, world.getEntityStore().getStore());
        }
    }

    public static boolean outsideRadius(ComponentAccessor<EntityStore> buffer, Ref<EntityStore> player,
            PedestalBlockComponent pedestal) {
        Vector3i pedestalLoc = pedestal.getLocation();
        TransformComponent transform = buffer.getComponent(player, TransformComponent.getComponentType());
        if (pedestalLoc == null || transform == null || transform.getPosition() == null) {
            return false;
        }
        var center = new Vector3d(
                pedestalLoc.x() + 0.5,
                pedestalLoc.y() + 0.5,
                pedestalLoc.z() + 0.5);
        double maxRadius = pedestal.getMaxRadius();
        return transform.getPosition().distanceSquared(center) > maxRadius * maxRadius;
    }
}
