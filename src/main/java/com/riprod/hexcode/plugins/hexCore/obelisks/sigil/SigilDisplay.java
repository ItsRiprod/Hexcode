package com.riprod.hexcode.plugins.hexCore.obelisks.sigil;

import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import org.joml.Vector3d;
import org.joml.Vector3i;

import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.asset.type.model.config.Model;
import com.hypixel.hytale.server.core.asset.type.model.config.ModelAsset;
import com.hypixel.hytale.server.core.asset.type.model.config.ModelAttachment;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.tracker.NetworkId;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.glyphs.utils.GlyphModelUtil;
import com.riprod.hexcode.core.common.hexes.component.SigilStroke;

public final class SigilDisplay {
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private static final String BASE_MODEL = "Glyph_Template";
    private static final float DISPLAY_HEIGHT = 1.75f;
    private static final float DISPLAY_SCALE = 1.0f;

    private SigilDisplay() {
    }

    public static void refresh(CommandBuffer<EntityStore> buffer, SigilSessionState state,
            Vector3i obeliskPos, @Nullable List<SigilStroke> sigil) {
        despawn(buffer, state);
        if (sigil == null || sigil.isEmpty()) return;

        var modelAsset = ModelAsset.getAssetMap().getAsset(BASE_MODEL);
        if (modelAsset == null) {
            LOGGER.atWarning().log("[hexcode] sigil display skipped: model %s is missing", BASE_MODEL);
            return;
        }
        ModelAttachment[] attachments = GlyphModelUtil.deriveFromStrokes(sigil);
        if (attachments.length == 0) return;

        var scaled = Model.createScaledModel(modelAsset, DISPLAY_SCALE);
        var model = GlyphModelUtil.rebuild(scaled, attachments, scaled.getBoundingBox());

        var holder = EntityStore.REGISTRY.newHolder();
        holder.addComponent(TransformComponent.getComponentType(), new TransformComponent(
                new Vector3d(obeliskPos.x + 0.5, obeliskPos.y + DISPLAY_HEIGHT, obeliskPos.z + 0.5),
                new Rotation3f()));
        holder.addComponent(UUIDComponent.getComponentType(), new UUIDComponent(UUID.randomUUID()));
        holder.ensureComponent(EntityStore.REGISTRY.getNonSerializedComponentType());
        holder.addComponent(NetworkId.getComponentType(),
                new NetworkId(buffer.getExternalData().takeNextNetworkId()));
        holder.addComponent(ModelComponent.getComponentType(), new ModelComponent(model));

        state.setDisplayRef(buffer.addEntity(holder, AddReason.SPAWN));
    }

    public static void despawn(CommandBuffer<EntityStore> buffer, SigilSessionState state) {
        var ref = state.getDisplayRef();
        if (ref != null && ref.isValid()) {
            buffer.tryRemoveEntity(ref, RemoveReason.REMOVE);
        }
        state.setDisplayRef(null);
    }
}
