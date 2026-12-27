package com.riprod.hexcode.plugins.elementalism.components.assets;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import org.bson.BsonValue;

import com.hypixel.hytale.assetstore.map.CaseInsensitiveHashStrategy;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.codec.WrappedCodec;
import com.hypixel.hytale.codec.codecs.map.Float2ObjectMapCodec;
import com.hypixel.hytale.codec.codecs.map.MapCodec;
import com.hypixel.hytale.codec.exception.CodecException;
import com.hypixel.hytale.codec.schema.SchemaContext;
import com.hypixel.hytale.codec.schema.config.ObjectSchema;
import com.hypixel.hytale.codec.schema.config.Schema;
import com.hypixel.hytale.codec.schema.config.StringSchema;
import com.hypixel.hytale.codec.util.RawJsonReader;
import com.hypixel.hytale.codec.validation.ValidationResults;
import com.hypixel.hytale.codec.validation.Validator;
import com.riprod.hexcode.plugins.elementalism.charges.ElementalStage;

import it.unimi.dsi.fastutil.objects.ObjectOpenCustomHashSet;

public final class ElementStages {
    public static final ElementStages EMPTY = new ElementStages(new String[0], new Entry[0]);
    public static final Codec<ElementStages> CODEC = new StagesCodec();
    public static final Validator<ElementStages> VALIDATOR = new StagesValidator();

    private final String[] keys;
    private final Entry[] entries;
    private final List<Entry> view;

    private ElementStages(String[] keys, Entry[] entries) {
        this.keys = keys;
        this.entries = entries;
        this.view = List.of(entries);
    }

    public List<Entry> entries() {
        return this.view;
    }

    @Nullable
    public Entry stageFor(float charge) {
        for (var i = this.entries.length - 1; i >= 0; i--) {
            if (this.entries[i].threshold() <= charge) {
                return this.entries[i];
            }
        }
        return null;
    }

    @Nullable
    public ElementalStage byId(String stageId) {
        for (var entry : this.entries) {
            if (entry.stage().getId().equalsIgnoreCase(stageId)) {
                return entry.stage();
            }
        }
        return null;
    }

    private static ElementStages of(Map<String, ElementalStage> raw) {
        var parsed = new ArrayList<Map.Entry<String, Entry>>(raw.size());
        for (var e : raw.entrySet()) {
            try {
                parsed.add(Map.entry(e.getKey(), new Entry(Float.parseFloat(e.getKey()), e.getValue())));
            } catch (NumberFormatException ex) {
                throw new CodecException("Stage threshold '" + e.getKey() + "' is not a number", ex);
            }
        }
        parsed.sort(Comparator.comparingDouble(p -> p.getValue().threshold()));
        return new ElementStages(
                parsed.stream().map(Map.Entry::getKey).toArray(String[]::new),
                parsed.stream().map(Map.Entry::getValue).toArray(Entry[]::new));
    }

    private Map<String, ElementalStage> toMap() {
        var map = new LinkedHashMap<String, ElementalStage>(this.entries.length);
        for (var i = 0; i < this.entries.length; i++) {
            map.put(this.keys[i], this.entries[i].stage());
        }
        return map;
    }

    public record Entry(float threshold, ElementalStage stage) {
    }

    private static final class StagesCodec implements Codec<ElementStages>, WrappedCodec<ElementalStage> {
        private final MapCodec<ElementalStage, LinkedHashMap<String, ElementalStage>> map =
                new MapCodec<>(ElementalStage.CODEC, LinkedHashMap::new, false);

        @Override
        public Codec<ElementalStage> getChildCodec() {
            return ElementalStage.CODEC;
        }

        @Override
        public ElementStages decode(BsonValue bsonValue, ExtraInfo extraInfo) {
            return of(this.map.decode(bsonValue, extraInfo));
        }

        @Override
        public ElementStages decodeJson(@Nonnull RawJsonReader reader, ExtraInfo extraInfo) throws IOException {
            return of(this.map.decodeJson(reader, extraInfo));
        }

        @Override
        public BsonValue encode(ElementStages stages, ExtraInfo extraInfo) {
            return this.map.encode(stages.toMap(), extraInfo);
        }

        @Nonnull
        @Override
        public Schema toSchema(@Nonnull SchemaContext context) {
            var schema = new ObjectSchema();
            var name = new StringSchema();
            name.setPattern(Float2ObjectMapCodec.FLOAT_PATTERN);
            name.setMarkdownDescription("Charge threshold at which the stage is reached");
            schema.setPropertyNames(name);
            schema.setAdditionalProperties(context.refDefinition(ElementalStage.CODEC));
            return schema;
        }
    }

    private static final class StagesValidator implements Validator<ElementStages> {
        @Override
        public void accept(ElementStages stages, ValidationResults results) {
            if (stages == null) {
                return;
            }
            var ids = new ObjectOpenCustomHashSet<String>(CaseInsensitiveHashStrategy.getInstance());
            for (var i = 0; i < stages.entries.length; i++) {
                var threshold = stages.entries[i].threshold();
                if (!(threshold >= 0f) || Float.isInfinite(threshold)) {
                    results.fail("Stage threshold '" + stages.keys[i] + "' must be a finite non-negative number");
                }
                if (i > 0 && stages.entries[i - 1].threshold() == threshold) {
                    results.fail("Stage thresholds '" + stages.keys[i - 1] + "' and '" + stages.keys[i] + "' are the same charge");
                }
                var id = stages.entries[i].stage().getId();
                if (id != null && !ids.add(id)) {
                    results.fail("Stage Id '" + id + "' is used by more than one stage");
                }
            }
        }

        @Override
        public void updateSchema(SchemaContext context, Schema target) {
        }
    }
}
