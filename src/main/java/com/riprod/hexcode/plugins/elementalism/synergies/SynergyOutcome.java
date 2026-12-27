package com.riprod.hexcode.plugins.elementalism.synergies;

import java.util.List;

import javax.annotation.Nullable;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;
import com.hypixel.hytale.codec.schema.SchemaContext;
import com.hypixel.hytale.codec.schema.config.Schema;
import com.hypixel.hytale.codec.validation.ValidationResults;
import com.hypixel.hytale.codec.validation.Validator;
import com.hypixel.hytale.codec.validation.Validators;
import com.riprod.hexcode.core.common.effects.registry.GlyphEffects;
import com.riprod.hexcode.plugins.elementalism.synergies.actions.SynergyAction;
import com.riprod.hexcode.plugins.elementalism.synergies.actions.SynergyActions;

public final class SynergyOutcome {
    private static final Codec<Retention> RETENTION_CODEC = new EnumCodec<>(Retention.class);

    public static final BuilderCodec<SynergyOutcome> CODEC;
    public static final Validator<SynergyOutcome> ENTITY_VALIDATOR = new TargetValidator(true);
    public static final Validator<SynergyOutcome> BLOCK_VALIDATOR = new TargetValidator(false);

    private Retention existing = Retention.KEEP;
    private Retention incoming = Retention.KEEP;
    private float strength = 1f;
    private float strengthPerExisting = 0f;
    private String effectsId;
    private List<SynergyAction> actions = List.of();

    private SynergyOutcome() {
    }

    public Retention getExisting() {
        return this.existing;
    }

    public Retention getIncoming() {
        return this.incoming;
    }

    public float strengthFor(int matchedStatuses) {
        return this.strength + this.strengthPerExisting * matchedStatuses;
    }

    @Nullable
    public GlyphEffects getEffects() {
        return this.effectsId != null ? GlyphEffects.getAssetMap().getAsset(this.effectsId) : null;
    }

    public List<SynergyAction> getActions() {
        return this.actions;
    }

    private record TargetValidator(boolean entity) implements Validator<SynergyOutcome> {
        @Override
        public void accept(SynergyOutcome outcome, ValidationResults results) {
            if (outcome == null) {
                return;
            }
            for (var action : outcome.actions) {
                if (this.entity ? !action.supportsEntity() : !action.supportsBlock()) {
                    results.fail("Action '" + SynergyActions.CODEC.getIdFor(action.getClass())
                            + "' does not support " + (this.entity ? "entities" : "blocks"));
                }
            }
            if (!this.entity && (outcome.strength != 1f || outcome.strengthPerExisting != 0f)) {
                results.fail("Strength does not apply to blocks");
            }
        }

        @Override
        public void updateSchema(SchemaContext context, Schema target) {
        }
    }

    static {
        CODEC = BuilderCodec.builder(SynergyOutcome.class, SynergyOutcome::new)
                .append(new KeyedCodec<>("Existing", RETENTION_CODEC),
                        (o, v) -> o.existing = v, o -> o.existing)
                .addValidator(Validators.nonNull())
                .documentation("Whether the matched statuses stay or are removed")
                .add()
                .append(new KeyedCodec<>("Incoming", RETENTION_CODEC),
                        (o, v) -> o.incoming = v, o -> o.incoming)
                .addValidator(Validators.nonNull())
                .documentation("Whether the incoming stage still applies or is consumed by the synergy")
                .add()
                .<Float>append(new KeyedCodec<>("Strength", Codec.FLOAT),
                        (o, v) -> o.strength = v, o -> o.strength)
                .addValidator(Validators.min(0.0f))
                .documentation("Multiplies the damage, heal and status duration of the hit. Every synergy that fires multiplies the total")
                .add()
                .<Float>append(new KeyedCodec<>("StrengthPerExisting", Codec.FLOAT),
                        (o, v) -> o.strengthPerExisting = v, o -> o.strengthPerExisting)
                .addValidator(Validators.min(0.0f))
                .documentation("Added to Strength once for every matched status")
                .add()
                .append(new KeyedCodec<>("Effects", GlyphEffects.CHILD_ASSET_CODEC),
                        (o, v) -> o.effectsId = v, o -> o.effectsId)
                .addValidatorLate(() -> GlyphEffects.VALIDATOR_CACHE.getValidator().late())
                .documentation("Effects composed over the incoming stage's landing")
                .add()
                .append(new KeyedCodec<>("Actions", new ArrayCodec<>(SynergyActions.CODEC, SynergyAction[]::new)),
                        (o, v) -> o.actions = List.of(v), o -> o.actions.toArray(SynergyAction[]::new))
                .documentation("Actions run when the hit has landed, after the matched statuses are resolved")
                .add()
                .build();
    }
}
