package com.riprod.hexcode.plugins.hexCore.glyphs.effects.illuminate;

import java.util.Arrays;

import javax.annotation.Nullable;

import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.Vector3i;

import com.hypixel.hytale.builtin.mounts.MountedComponent;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.math.util.MathUtil;
import com.hypixel.hytale.protocol.ColorLight;
import com.hypixel.hytale.server.core.modules.entity.component.DynamicLight;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.core.common.construct.state.ConstructStateUtil;
import com.riprod.hexcode.core.common.construct.system.HexConstructSpawner;
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.component.Slot;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.variables.EntityVar;
import com.riprod.hexcode.core.common.glyphs.variables.HexVar;
import com.riprod.hexcode.plugins.hexCore.glyphs.effects.illuminate.utils.GlowUtil;
import com.riprod.hexcode.utils.HexVarUtil;
import com.riprod.hexcode.utils.MountUtils;
import com.riprod.hexcode.utils.VfxUtil;

public class IlluminateGlyph extends GlyphAsset {

    public static final String TYPE = "Illuminate";

    private int lightRadius = 8;

    public static final BuilderCodec<IlluminateGlyph> CODEC = BuilderCodec
            .builder(IlluminateGlyph.class, IlluminateGlyph::new, GlyphAsset.ABSTRACT_CODEC)
            .append(new KeyedCodec<>("LightRadius", Codec.INTEGER, true),
                    (c, v) -> c.lightRadius = v, c -> c.lightRadius)
            .add()
            .build();

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        CommandBuffer<EntityStore> accessor = hexContext.getAccessor();

        double mode = HexVarUtil.numberOrSlotDefault(
                glyph.readSlot(IlluminateGlyphSlots.MODE, hexContext),
                getSlot(IlluminateGlyphSlots.MODE)).doubleValue();
        float seconds = HexVarUtil.numberOrSlotDefault(
                glyph.readSlot(IlluminateGlyphSlots.DURATION, hexContext),
                getSlot(IlluminateGlyphSlots.DURATION)).floatValue();
        if (seconds <= 0f) {
            finish(glyph, hexContext);
            return;
        }

        var effects = EffectsUtils.resolve(this, hexContext);
        ColorLight light = GlowUtil.toColorLight(VfxUtil.resolvePrimaryColorRaw(effects), lightRadius);
        Vector3f boxColor = VfxUtil.resolvePrimaryColor(effects);
        boolean showBox = mode == 0;

        HexVar targetSlot = glyph.readSlot(IlluminateGlyphSlots.TARGET, hexContext);
        if (targetSlot == null) {
            finish(glyph, hexContext);
            return;
        }

        var targetRef = targetSlot instanceof EntityVar entityVar ? entityVar.getRef(accessor) : null;
        var position = targetSlot instanceof EntityVar ? null : targetSlot.position(accessor);
        if (position == null && (targetRef == null || !targetRef.isValid())) {
            finish(glyph, hexContext);
            return;
        }

        // blocks can't be lit, and mode -1 wants a separate entity
        if (targetRef != null && mode >= 0) {
            glowEntity(glyph, hexContext, targetRef, light, boxColor, seconds, showBox);
        } else if (!spawnLight(glyph, hexContext, targetRef, position, light, boxColor, seconds, showBox)) {
            return;
        }

        fireImmediate(glyph, hexContext);
        // Next is deferred to the construct's onEnd
    }

    private void glowEntity(Glyph glyph, HexContext hexContext, Ref<EntityStore> targetRef, ColorLight light,
            Vector3f boxColor, float seconds, boolean showBox) {
        var accessor = hexContext.getAccessor();
        var previousLight = resolvePreviousLight(accessor, targetRef);
        HexConstructSpawner.abortExisting(accessor, targetRef, TYPE);
        var state = new IlluminateState(seconds, showBox, false,
                GlowUtil.nextVolumeId(), boxColor, glyph.getNextLinks(), null, previousLight);
        accessor.putComponent(targetRef, DynamicLight.getComponentType(), new DynamicLight(light));
        HexConstructSpawner.applyWithState(accessor, targetRef, hexContext, glyph, TYPE, state);
        var center = EffectsUtils.entityCenter(targetRef, accessor);
        if (center != null) {
            EffectsUtils.render(EffectSlot.Start, this, hexContext, center, accessor);
        }
    }

    private boolean spawnLight(Glyph glyph, HexContext hexContext, @Nullable Ref<EntityStore> mountTo,
            @Nullable Vector3d position, ColorLight light, Vector3f boxColor, float seconds, boolean showBox) {
        var accessor = hexContext.getAccessor();
        var blockPos = position != null
                ? new Vector3i(MathUtil.floor(position.x() - 0.5), MathUtil.floor(position.y() - 0.5),
                        MathUtil.floor(position.z() - 0.5))
                : null;
        var spawnPos = position != null ? position : entityPosition(accessor, mountTo);
        var state = new IlluminateState(seconds, showBox, true,
                GlowUtil.nextVolumeId(), boxColor, glyph.getNextLinks(), blockPos, null);
        // the construct goes into the holder because a fresh ref is not valid yet
        var holder = HexConstructSpawner.createWithState(
                accessor, hexContext, glyph, TYPE, spawnPos, state);
        if (holder == null) {
            return false;
        }
        holder.addComponent(DynamicLight.getComponentType(), new DynamicLight(light));
        if (mountTo != null) {
            holder.addComponent(MountedComponent.getComponentType(),
                    MountUtils.attach(mountTo, new Vector3f()));
        }
        accessor.addEntity(holder, AddReason.SPAWN);
        EffectsUtils.render(EffectSlot.Start, this, hexContext, spawnPos, accessor);
        return true;
    }

    private static Vector3d entityPosition(CommandBuffer<EntityStore> accessor, Ref<EntityStore> ref) {
        var transform = accessor.getComponent(ref, TransformComponent.getComponentType());
        return transform != null ? new Vector3d(transform.getPosition()) : new Vector3d();
    }

    private static ColorLight resolvePreviousLight(CommandBuffer<EntityStore> accessor, Ref<EntityStore> targetRef) {
        var existing = ConstructStateUtil.findState(accessor, targetRef, TYPE, IlluminateState.class);
        if (existing != null) {
            return existing.getPreviousLight();
        }
        var current = accessor.getComponent(targetRef, DynamicLight.getComponentType());
        return current != null ? new ColorLight(current.getColorLight()) : null;
    }

    // no glow to attach; still fire Immediate and continue the main chain
    private void finish(Glyph glyph, HexContext hexContext) {
        fireImmediate(glyph, hexContext);
        HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
    }

    private void fireImmediate(Glyph glyph, HexContext hexContext) {
        Slot immediate = glyph.getSlot(IlluminateGlyphSlots.IMMEDIATE);
        if (immediate != null && immediate.getLinks().length > 0) {
            HexContext immediateCtx = hexContext.branch();
            HexExecuter.continueExecution(Arrays.asList(immediate.getLinks()), immediateCtx);
        }
    }
}
