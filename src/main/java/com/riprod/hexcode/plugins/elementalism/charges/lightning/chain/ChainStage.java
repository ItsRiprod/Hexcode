package com.riprod.hexcode.plugins.elementalism.charges.lightning.chain;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import org.joml.Vector3d;
import org.joml.Vector3i;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.core.common.effects.registry.GlyphEffects;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.plugins.elementalism.charges.common.strike.StrikeStage;
import com.riprod.hexcode.plugins.elementalism.utils.LandingUtils;
import com.riprod.hexcode.plugins.elementalism.utils.SynergyUtils.Result;
import com.riprod.hexcode.plugins.hexCore.glyphs.selectors.arc.utils.ArcUtils;

public class ChainStage extends StrikeStage {
    public static final String TYPE = "Chain";
    public static final BuilderCodec<ChainStage> CODEC;

    private float range = 6f;
    private int jumps = 4;
    private float jumpFalloff = 0.75f;

    @Override
    public boolean supportsBlock() {
        return true;
    }

    @Override
    public boolean isArea() {
        return true;
    }

    @Override
    public boolean applyEntity(Ref<EntityStore> target, float strength, HexContext ctx,
            CommandBuffer<EntityStore> buffer) {
        return chain(target, null, new HashSet<>(), ctx, buffer);
    }

    @Override
    public boolean applyBlock(Vector3i block, HexContext ctx, CommandBuffer<EntityStore> buffer) {
        var changed = super.applyBlock(block, ctx, buffer);
        var origin = EffectsUtils.blockCenter(block);
        var visited = new HashSet<UUID>();
        return chain(nearest(origin, visited, buffer), origin, visited, ctx, buffer) || changed;
    }

    private boolean chain(@Nullable Ref<EntityStore> first, @Nullable Vector3d origin, Set<UUID> visited,
            HexContext ctx, CommandBuffer<EntityStore> buffer) {
        var effects = Result.NONE.landing(this);
        var landed = false;
        var amount = this.damage;
        var from = origin;
        var target = first;
        for (int hop = 0; target != null && hop <= this.jumps; hop++) {
            var center = EffectsUtils.entityCenter(target, buffer);
            if (center == null) {
                break;
            }
            var uuid = buffer.getComponent(target, UUIDComponent.getComponentType());
            if (uuid != null) {
                visited.add(uuid.getUuid());
            }
            landed |= hop(target, from, center, amount, effects, ctx, buffer);
            amount *= this.jumpFalloff;
            from = center;
            target = nearest(center, visited, buffer);
        }
        return landed;
    }

    private boolean hop(Ref<EntityStore> target, @Nullable Vector3d from, Vector3d to, float amount,
            GlyphEffects effects, HexContext ctx, CommandBuffer<EntityStore> buffer) {
        if (from != null) {
            ArcUtils.draw(from, to, effects, buffer);
        }
        var landed = LandingUtils.onEntity(this, target, ctx.getRootRef(), buffer,
                strength -> strike(target, amount * strength, ctx, buffer)).landed();
        if (landed && from != null) {
            EffectsUtils.render(EffectSlot.Entity, effects, to, null, 1.0f, null, buffer);
        }
        return landed;
    }

    @Nullable
    private Ref<EntityStore> nearest(Vector3d from, Set<UUID> visited, CommandBuffer<EntityStore> buffer) {
        return ArcUtils.getNextArcTarget(from, this.range, visited,
                ref -> buffer.getComponent(ref, EntityStatMap.getComponentType()) != null, buffer);
    }

    static {
        CODEC = BuilderCodec.builder(ChainStage.class, ChainStage::new, StrikeStage.CODEC)
                .<Float>append(new KeyedCodec<>("Range", Codec.FLOAT),
                        (t, v) -> t.range = v, t -> t.range)
                .addValidator(Validators.greaterThan(0.0f))
                .documentation("Blocks a jump can cross to the nearest entity that was not hit yet, the caster included")
                .add()
                .<Integer>append(new KeyedCodec<>("Jumps", Codec.INTEGER),
                        (t, v) -> t.jumps = v, t -> t.jumps)
                .addValidator(Validators.min(0))
                .documentation("Jumps after the first hit")
                .add()
                .<Float>append(new KeyedCodec<>("JumpFalloff", Codec.FLOAT),
                        (t, v) -> t.jumpFalloff = v, t -> t.jumpFalloff)
                .addValidator(Validators.range(0.0f, 1.0f))
                .documentation("Share of the previous damage each jump deals")
                .add()
                .build();
    }
}
