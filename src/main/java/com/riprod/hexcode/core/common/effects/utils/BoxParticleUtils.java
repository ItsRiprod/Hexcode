package com.riprod.hexcode.core.common.effects.utils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nonnull;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.joml.Vector3f;

import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.protocol.Color;
import com.hypixel.hytale.protocol.Direction;
import com.hypixel.hytale.protocol.EmitShape;
import com.hypixel.hytale.protocol.EntityPart;
import com.hypixel.hytale.protocol.FXRenderMode;
import com.hypixel.hytale.protocol.ParticleRotationInfluence;
import com.hypixel.hytale.protocol.ParticleScaleRatioConstraint;
import com.hypixel.hytale.protocol.ParticleUVOption;
import com.hypixel.hytale.protocol.Range;
import com.hypixel.hytale.protocol.RangeVector2f;
import com.hypixel.hytale.protocol.Rangef;
import com.hypixel.hytale.protocol.Size;
import com.hypixel.hytale.protocol.SoftParticle;
import com.hypixel.hytale.server.core.asset.type.model.config.ModelParticle;
import com.hypixel.hytale.server.core.asset.type.particle.config.Particle;
import com.hypixel.hytale.server.core.asset.type.particle.config.ParticleAnimationFrame;
import com.hypixel.hytale.server.core.asset.type.particle.config.ParticleSpawner;
import com.hypixel.hytale.server.core.asset.type.particle.config.ParticleSpawnerGroup;
import com.hypixel.hytale.server.core.asset.type.particle.config.ParticleSystem;

import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;

public final class BoxParticleUtils {

    private static final String FACE_ID = "Hexcode_Box_Face_%d_%d_%d";
    private static final String QUAD_ID = "Hexcode_Box_Quad_%d_%d_%d";
    private static final String TEXTURE = "Particles/Hexcode/White.png";
    private static final int TEXTURE_SIZE = 32;

    private static final float FINE_STEP = 1.04f;
    private static final float COARSE_STEP = 1.1f;
    private static final float COARSE_BELOW = 1f / 8f;
    private static final float MIN_HEIGHT = 1f / 128f;
    private static final float[] HEIGHTS = heights();
    private static final float[] BORDERS = { 0.01f, 0.02f, 0.04f, 0.08f };
    private static final float MAX_BORDER_SHARE = 0.25f;
    private static final double BLOCK_BORDER = 0.04;
    private static final int ALPHA_LEVELS = 4;

    private static final float FACE_OPACITY = 0.3f;
    private static final float EDGE_OPACITY = 0.85f;
    private static final float HIGHLIGHT = 0.35f;
    private static final double MIN_AXIS = 0.02;

    private static final float LIFE_SECONDS = 1_000_000f;
    private static final float CULL_DISTANCE = 150f;
    private static final float BOUNDING_RADIUS = 32f;

    private BoxParticleUtils() {
    }

    public static void registerAssets() {
        var quads = new LinkedHashMap<String, ParticleSpawner>();
        var faces = new ArrayList<ParticleSystem>();
        for (int height = 0; height < HEIGHTS.length; height++) {
            for (int border = 0; border < BORDERS.length; border++) {
                for (int level = 1; level <= ALPHA_LEVELS; level++) {
                    faces.add(face(quads, height, border, level));
                }
            }
        }
        ParticleSpawner.getAssetStore().loadAssets(DefaultAssetMap.DEFAULT_PACK_KEY, List.copyOf(quads.values()));
        ParticleSystem.getAssetStore().loadAssets(DefaultAssetMap.DEFAULT_PACK_KEY, faces);
    }

    @Nonnull
    public static ModelParticle[] box(@Nonnull Vector3dc size, @Nonnull Color color, float alpha) {
        if (alpha <= 0f) {
            return new ModelParticle[0];
        }
        var full = new Vector3d(size).max(new Vector3d(MIN_AXIS));
        var border = BLOCK_BORDER * Math.sqrt(full.get(full.maxComponent()));
        var level = Math.clamp((int) Math.ceil(alpha * ALPHA_LEVELS), 1, ALPHA_LEVELS);
        var tint = new Color(highlight(color.red), highlight(color.green), highlight(color.blue));
        var parts = new ArrayList<ModelParticle>(6);
        for (int side = -1; side <= 1; side += 2) {
            var half = new Vector3d(full).mul(0.5 * side);
            parts.add(place(full.x, full.y, border, level, tint, new Vector3f(0f, 0f, (float) half.z), 0f, 0f));
            parts.add(place(full.z, full.y, border, level, tint, new Vector3f((float) half.x, 0f, 0f), 90f, 0f));
            parts.add(place(full.x, full.z, border, level, tint, new Vector3f(0f, (float) half.y, 0f), 0f, 90f));
        }
        return parts.toArray(ModelParticle[]::new);
    }

    private static ModelParticle place(double width, double height, double border, int level, Color tint,
            Vector3f offset, float yaw, float pitch) {
        var length = Math.max(width, height);
        var system = String.format(FACE_ID, nearest(HEIGHTS, Math.min(width, height) / length),
                nearest(BORDERS, border / length), level);
        var roll = height > width ? 90f : 0f;
        return new ModelParticle(system, EntityPart.Self, null, tint, (float) length, offset,
                new Direction(yaw, pitch, roll), false, true);
    }

    private static int nearest(float[] steps, double wanted) {
        var best = 0;
        for (int i = 1; i < steps.length; i++) {
            if (Math.abs(steps[i] - wanted) < Math.abs(steps[best] - wanted)) {
                best = i;
            }
        }
        return best;
    }

    private static float[] heights() {
        var steps = new FloatArrayList();
        for (var height = 1f; height > MIN_HEIGHT; height /= height > COARSE_BELOW ? FINE_STEP : COARSE_STEP) {
            steps.add(height);
        }
        steps.add(MIN_HEIGHT);
        return steps.toFloatArray();
    }

    private static byte highlight(byte channel) {
        var value = channel & 0xFF;
        return (byte) Math.round(value + (255 - value) * HIGHLIGHT);
    }

    private static ParticleSystem face(Map<String, ParticleSpawner> quads, int heightIndex, int borderIndex,
            int level) {
        var height = HEIGHTS[heightIndex];
        var border = Math.min(BORDERS[borderIndex], height * MAX_BORDER_SHARE);
        var alpha = level / (float) ALPHA_LEVELS;
        var fill = quad(quads, 1f, height, FACE_OPACITY * alpha);
        var along = quad(quads, 1f, border, EDGE_OPACITY * alpha);
        var across = quad(quads, border, height - 2f * border, EDGE_OPACITY * alpha);
        var groups = new ParticleSpawnerGroup[] {
                group(fill, 0f, 0f),
                group(along, 0f, (height - border) / 2f),
                group(along, 0f, (border - height) / 2f),
                group(across, (1f - border) / 2f, 0f),
                group(across, (border - 1f) / 2f, 0f)
        };
        return new ParticleSystem(String.format(FACE_ID, heightIndex, borderIndex, level), 0f, groups,
                CULL_DISTANCE, BOUNDING_RADIUS, false);
    }

    private static ParticleSpawnerGroup group(String spawner, float x, float y) {
        return new ParticleSpawnerGroup(spawner, new Vector3f(x, y, 0f), null, false, null, null, 0f, null, 1, 0,
                null, null, null);
    }

    private static String quad(Map<String, ParticleSpawner> quads, float width, float height, float opacity) {
        var id = String.format(QUAD_ID, Math.round(width * 10_000), Math.round(height * 10_000),
                Math.round(opacity * 1_000));
        quads.computeIfAbsent(id, key -> spawner(key, width, height, opacity));
        return id;
    }

    private static ParticleSpawner spawner(String id, float width, float height, float opacity) {
        var scale = new RangeVector2f(new Rangef(width, width), new Rangef(height, height));
        var initial = new ParticleAnimationFrame(null, scale, null, null, opacity);
        var steady = new ParticleAnimationFrame(null, null, null, null, 1f);
        var particle = new Particle(TEXTURE, new Size(TEXTURE_SIZE, TEXTURE_SIZE), ParticleUVOption.None,
                ParticleScaleRatioConstraint.None, SoftParticle.Disable, 1f, 0f, 0f, 0f, 0f, false, initial, null,
                Int2ObjectMaps.singleton(0, steady));
        return new ParticleSpawner(id, particle, FXRenderMode.BlendLinear, EmitShape.Sphere, null, false, 0f,
                ParticleRotationInfluence.None, true, false, 0f, 0f, null, 0f, false, new Range(1, 1), 0f, 1,
                new Rangef(LIFE_SECONDS, LIFE_SECONDS), new Rangef(1f, 1f), true, null, null, 0f, null, null, null);
    }
}
