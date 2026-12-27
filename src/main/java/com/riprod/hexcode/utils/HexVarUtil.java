package com.riprod.hexcode.utils;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.math.vector.Vector3dUtil;

import org.joml.Vector3d;
import org.joml.Vector3i;

import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.TargetUtil;
import com.riprod.hexcode.core.common.glyphs.registry.SlotConfig;
import com.riprod.hexcode.core.common.glyphs.variables.EntityVar;
import com.riprod.hexcode.core.common.glyphs.variables.HexVar;
import com.riprod.hexcode.core.common.glyphs.variables.VarType;

public class HexVarUtil {

    public static final String NONE = "[none]";

    private HexVarUtil() {
    }

    @Nonnull
    public static String valueText(@Nullable HexVar value) {
        if (value == null)
            return NONE;
        var described = value.describe();
        var split = described.indexOf(": ");
        return split >= 0 ? described.substring(split + 2) : described;
    }

    public static Double numberOrDefault(@Nullable HexVar var, Double defaultValue) {
        if (var == null)
            return defaultValue;
        Double s = var.scalar();
        return s == null || !Double.isFinite(s) ? defaultValue : s;
    }

    public static Double numberOrSlotDefault(@Nullable HexVar var, @Nullable SlotConfig slot) {
        Double fallback = slot != null ? slot.getDefaultValue() : null;
        return numberOrDefault(var, fallback != null ? fallback : 0.0);
    }

    @Nullable
    public static Vector3d resolveEyePosition(@Nullable HexVar var,
            @Nonnull ComponentAccessor<EntityStore> accessor) {
        if (var instanceof EntityVar entityVar) {
            var entityRef = entityVar.getRef(accessor);
            if (entityRef != null && entityRef.isValid()) {
                HeadRotation headRot = accessor.getComponent(entityRef, HeadRotation.getComponentType());
                if (headRot != null) {
                    return TargetUtil.getLook(entityRef, accessor).getPosition();
                }
                TransformComponent tc = accessor.getComponent(entityRef, TransformComponent.getComponentType());
                if (tc != null)
                    return new Vector3d(tc.getPosition());
            }
        }
        if (var == null) return new Vector3d();
        return var.position(accessor);
    }

    @Nullable
    public static Vector3i blockPosition(@Nullable HexVar var, @Nonnull ComponentAccessor<EntityStore> accessor) {
        if (var == null || !var.isFinite() || var.type() == VarType.ROTATION) {
            return null;
        }
        var position = var.position(accessor);
        return position != null ? Vector3dUtil.toVector3i(position) : null;
    }

    public static double axis(Rotation3f pos, int axis) {
        return switch (axis) {
            case 0 -> pos.x();
            case 1 -> pos.y();
            case 2 -> pos.z();
            default -> 0;
        };
    }
    public static double axis(Vector3d pos, int axis) {
        return switch (axis) {
            case 0 -> pos.x;
            case 1 -> pos.y;
            case 2 -> pos.z;
            default -> 0;
        };
    }
}
