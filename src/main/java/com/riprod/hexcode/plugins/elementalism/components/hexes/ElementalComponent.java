package com.riprod.hexcode.plugins.elementalism.components.hexes;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import java.util.Objects;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.api.event.BranchEndEvent;
import com.riprod.hexcode.api.event.CastEvent;
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.cast.CastOverlay;
import com.riprod.hexcode.core.common.execution.cast.HexComponentRegistry;
import com.riprod.hexcode.core.common.execution.cast.component.CastEffectsComponent;
import com.riprod.hexcode.core.common.execution.cast.component.CastRate;
import com.riprod.hexcode.core.common.execution.cast.ecs.CastComponentType;
import com.riprod.hexcode.core.common.execution.cast.ecs.ConstructCastComponent;
import com.riprod.hexcode.core.common.execution.cast.ecs.LifecycleCastComponent;
import com.riprod.hexcode.core.common.execution.cast.ecs.TickingCastComponent;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.plugins.elementalism.charges.charging.ChargeInput;
import com.riprod.hexcode.plugins.elementalism.components.assets.ElementAsset;
import com.riprod.hexcode.plugins.elementalism.utils.DischargeUtils;

import it.unimi.dsi.fastutil.objects.Object2FloatMap;
import it.unimi.dsi.fastutil.objects.Object2FloatMaps;

public final class ElementalComponent
        implements TickingCastComponent, ConstructCastComponent, LifecycleCastComponent {

    private ElementCharge charge = new ElementCharge();
    @Nullable
    private String active;
    @Nullable
    private String vesselStage;
    @Nullable
    private String counted;

    public ElementalComponent() {
    }

    public void activate(@Nonnull String elementId, @Nonnull HexContext ctx) {
        activate(elementId);
        vessel(ctx, true);
    }

    private void activate(@Nonnull String elementId) {
        active = elementId;
        if (!charge.amounts.containsKey(elementId)) {
            charge.amounts.put(elementId, 0f);
        }
    }

    public static void onCast(@Nonnull CastEvent event) {
        event.getContext().get(TYPE).vessel(event.getContext(), true);
    }

    private void vessel(@Nonnull HexContext ctx, boolean force) {
        var element = active != null ? ElementAsset.getAssetMap().getAsset(active) : null;
        if (element == null) {
            return;
        }
        var stage = element.vesselStage(charge.amounts.getFloat(active));
        var stageId = stage != null ? stage.getId() : null;
        if (force || !Objects.equals(stageId, vesselStage)) {
            vesselStage = stageId;
            ctx.get(CastEffectsComponent.TYPE).setOverride(element.vessel(stage));
        }
        if (force) {
            announceStage(element);
        }
    }

    private boolean announceStage(@Nonnull ElementAsset element) {
        var entry = element.getStages().stageFor(charge.amounts.getFloat(active));
        if (entry == null || entry.threshold() <= charge.announced.getFloat(active)) {
            return false;
        }
        charge.announced.put(active, entry.threshold());
        return true;
    }

    public float charge(@Nonnull String elementId) {
        return charge.amounts.getFloat(elementId);
    }

    @Nonnull
    public Object2FloatMap<String> charges() {
        return Object2FloatMaps.unmodifiable(charge.amounts);
    }

    public float popSurplus(@Nonnull String elementId) {
        var element = ElementAsset.getAssetMap().getAsset(elementId);
        if (element == null) {
            return 0f;
        }
        var amount = charge.amounts.getFloat(elementId);
        var reached = element.getStages().stageFor(amount);
        var surplus = reached != null ? amount - reached.threshold() : amount;
        if (surplus > 0f) {
            charge.amounts.put(elementId, amount - surplus);
        }
        return surplus;
    }

    public float forfeit(@Nonnull String elementId, @Nonnull HexContext ctx) {
        if (elementId.equals(active)) {
            active = null;
            vesselStage = null;
            ctx.get(CastEffectsComponent.TYPE).setOverride(null);
        }
        if (elementId.equals(counted)) {
            ctx.get(ElementThreads.TYPE).remove(counted);
            counted = null;
        }
        charge.elapsed.removeFloat(elementId);
        charge.announced.removeFloat(elementId);
        return charge.amounts.removeFloat(elementId);
    }

    @Override
    public void onTick(float dt, @Nonnull Ref<EntityStore> host, @Nonnull HexContext ctx,
            @Nonnull CommandBuffer<EntityStore> buffer) {
        if (active == null) {
            return;
        }
        var element = ElementAsset.getAssetMap().getAsset(active);
        if (element == null) {
            return;
        }

        var t = charge.elapsed.getFloat(active);
        var branches = ctx.get(ElementThreads.TYPE).count(active);
        var method = element.getChargeRate();
        var input = new ChargeInput(t, branches, host, buffer);
        var rate = method.rate(method.measure(input)) * element.efficiency(input)
                * (1f + ctx.volatility().getSpent() / 100f)
                * ctx.rates().get(CHARGE, active);
        charge.amounts.put(active, Math.max(0f, charge.amounts.getFloat(active) + rate * dt));
        charge.elapsed.put(active, t + dt);
        if (ctx.rates().get(CHARGE, active) > 0f) {
            ctx.consumeVolatility(element.getDrainPerSecond() * dt);
        }
        vessel(ctx, false);
        var center = announceStage(element) ? EffectsUtils.entityCenter(host, buffer) : null;
        if (center != null) {
            EffectsUtils.render(EffectSlot.Reach, null, ctx, center, buffer);
        }
    }

    @Override
    public void onAttach(@Nonnull Ref<EntityStore> host, @Nullable Glyph holder, @Nonnull HexContext ctx,
            @Nonnull CommandBuffer<EntityStore> buffer) {
        charge = charge.hold(ctx);
        counted = active != null && ctx.rates().get(CHARGE, active) > 0f ? active : null;
        if (counted != null) {
            ctx.get(ElementThreads.TYPE).add(counted);
        }
    }

    @Override
    public void onRelease(@Nonnull Ref<EntityStore> host, @Nonnull HexContext ctx,
            @Nonnull CommandBuffer<EntityStore> buffer) {
        charge.release();
        if (counted != null) {
            ctx.get(ElementThreads.TYPE).remove(counted);
        }
    }

    @Override
    public void onBranchOpen(@Nonnull HexContext ctx, @Nonnull CommandBuffer<EntityStore> buffer) {
        charge.open();
    }

    @Override
    public void onBranchEnd(@Nonnull HexContext ctx, @Nonnull BranchEndEvent.Reason reason,
            @Nonnull CommandBuffer<EntityStore> buffer) {
        if (charge.close()) {
            if (reason == BranchEndEvent.Reason.ERROR) {
                DischargeUtils.reclaim(charge.amounts, ctx, buffer);
            } else {
                DischargeUtils.discharge(charge.amounts, charge.carrier(ctx).getDefaultVariable(), ctx, buffer);
            }
        }
        charge = new ElementCharge();
        active = null;
        ctx.get(CastEffectsComponent.TYPE).setOverride(null);
    }

    @Nonnull
    @Override
    public ElementalComponent copy() {
        var copy = branch();
        copy.charge = charge.copy();
        return copy;
    }

    @Nonnull
    @Override
    public ElementalComponent branch() {
        var child = new ElementalComponent();
        child.charge = charge;
        child.active = active;
        child.vesselStage = vesselStage;
        return child;
    }

    public static final class Overlay implements CastOverlay<ElementalComponent> {

        @Nullable
        private String element;
        private float charge;

        public Overlay() {
        }

        @Override
        public void applyTo(@Nonnull ElementalComponent target) {
            if (element == null) {
                return;
            }
            target.activate(element);
            target.charge.amounts.addTo(element, charge);
        }

        public static final BuilderCodec<Overlay> CODEC = BuilderCodec
                .builder(Overlay.class, Overlay::new)
                .appendInherited(new KeyedCodec<>("Element", Codec.STRING),
                        (o, v) -> o.element = v,
                        o -> o.element,
                        (o, p) -> o.element = p.element)
                .addValidator(ElementAsset.VALIDATOR_CACHE.getValidator())
                .documentation("Element the cast starts charging. Sets the active element.")
                .add()
                .<Float>appendInherited(new KeyedCodec<>("Charge", Codec.FLOAT),
                        (o, v) -> o.charge = v,
                        o -> o.charge,
                        (o, p) -> o.charge = p.charge)
                .documentation("Charge added to the element before the first glyph. Adds to earlier layers.")
                .add()
                .build();
    }

    public static final CastRate CHARGE = CastRate.register("Charge", ElementAsset.VALIDATOR_CACHE.getValidator());

    public static final CastComponentType<ElementalComponent> TYPE = HexComponentRegistry.register(
            ElementalComponent.class, "Elemental", Overlay.CODEC, a -> new ElementalComponent());
}
