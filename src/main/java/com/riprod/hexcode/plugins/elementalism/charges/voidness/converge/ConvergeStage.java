package com.riprod.hexcode.plugins.elementalism.charges.voidness.converge;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import org.joml.Vector3d;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.item.ItemComponent;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.selector.Selector;
import com.hypixel.hytale.server.core.modules.physics.component.Velocity;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.plugins.elementalism.charges.common.blast.BlastStage;
import com.riprod.hexcode.plugins.elementalism.charges.common.blast.StageDamageSource.Struck;
import com.riprod.hexcode.plugins.elementalism.components.hexes.ElementThreads;
import com.riprod.hexcode.plugins.elementalism.utils.LandingUtils;

public class ConvergeStage extends BlastStage {
    public static final String TYPE = "Converge";
    public static final BuilderCodec<ConvergeStage> CODEC;

    private float crushDamage = 0f;
    private boolean pullItems = false;

    @Override
    protected boolean detonate(Vector3d target, HexContext ctx, CommandBuffer<EntityStore> buffer) {
        return ctx.get(ElementThreads.TYPE).claim(getId()) && super.detonate(target, ctx, buffer);
    }

    @Override
    protected void onStruck(Vector3d center, List<Struck> struck, HexContext ctx, CommandBuffer<EntityStore> buffer) {
        crush(struck, ctx, buffer);
        if (this.pullItems && this.knockback != null) {
            pullItems(center, buffer);
        }
    }

    @Override
    @Nullable
    protected Vector3d pushVelocity(Ref<EntityStore> victim, Vector3d center, CommandBuffer<EntityStore> buffer) {
        var velocity = super.pushVelocity(victim, center, buffer);
        if (velocity == null) {
            return null;
        }
        var position = buffer.getComponent(victim, TransformComponent.getComponentType()).getPosition();
        var reach = Math.hypot(position.x - center.x, position.z - center.z) / this.explosion.getEntityRadius();
        return velocity.mul(reach, 1, reach).div(knockbackScale(victim, buffer));
    }

    private static double knockbackScale(Ref<EntityStore> victim, CommandBuffer<EntityStore> buffer) {
        var npc = buffer.getComponent(victim, NPCComponent.getComponentType());
        var role = npc != null ? npc.getRole() : null;
        return role != null && role.getKnockbackScale() > 0 ? role.getKnockbackScale() : 1;
    }

    private void crush(List<Struck> struck, HexContext ctx, CommandBuffer<EntityStore> buffer) {
        var amount = this.crushDamage * (struck.size() - 1);
        if (!(amount > 0f)) {
            return;
        }
        for (var victim : struck) {
            LandingUtils.strike(victim.ref(), this.explosion.getEntityDamageCause(), amount * victim.strength(),
                    ctx, buffer);
        }
    }

    private void pullItems(Vector3d center, CommandBuffer<EntityStore> buffer) {
        var items = new ArrayList<Ref<EntityStore>>();
        Selector.selectNearbyEntities(buffer, center, this.explosion.getEntityRadius(), items::add,
                ref -> buffer.getComponent(ref, ItemComponent.getComponentType()) != null);
        for (var item : items) {
            var velocity = buffer.getComponent(item, Velocity.getComponentType());
            var pull = pushVelocity(item, center, buffer);
            if (velocity != null && pull != null) {
                velocity.set(pull);
            }
        }
    }

    static {
        CODEC = BuilderCodec.builder(ConvergeStage.class, ConvergeStage::new, BlastStage.CODEC)
                .<Float>append(new KeyedCodec<>("CrushDamage", Codec.FLOAT),
                        (t, v) -> t.crushDamage = v, t -> t.crushDamage)
                .addValidator(Validators.min(0.0f))
                .documentation("Damage every victim takes on top for each other victim, with the damage cause of the explosion")
                .add()
                .append(new KeyedCodec<>("PullItems", Codec.BOOLEAN),
                        (t, v) -> t.pullItems = v, t -> t.pullItems)
                .documentation("Whether the Knockback also moves dropped items inside the entity radius")
                .add()
                .build();
    }
}
