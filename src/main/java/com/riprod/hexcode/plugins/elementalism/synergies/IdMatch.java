package com.riprod.hexcode.plugins.elementalism.synergies;

import java.util.List;

import javax.annotation.Nullable;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.schema.SchemaContext;
import com.hypixel.hytale.codec.schema.config.Schema;
import com.hypixel.hytale.codec.validation.ValidationResults;
import com.hypixel.hytale.codec.validation.Validator;
import com.hypixel.hytale.codec.validation.ValidatorCache;
import com.hypixel.hytale.codec.validation.Validators;

public final class IdMatch {
    public static final Validator<IdMatch> VALIDATOR = new SingleListValidator();

    @Nullable
    private String[] only;
    @Nullable
    private String[] except;

    private IdMatch() {
    }

    public static BuilderCodec<IdMatch> codec(ValidatorCache<String> ids) {
        return BuilderCodec.builder(IdMatch.class, IdMatch::new)
                .append(new KeyedCodec<>("Only", Codec.STRING_ARRAY),
                        (m, v) -> m.only = v, m -> m.only)
                .addValidator(Validators.uniqueInArray())
                .addValidator(ids.getArrayValidator())
                .documentation("Matches any of these ids")
                .add()
                .append(new KeyedCodec<>("Except", Codec.STRING_ARRAY),
                        (m, v) -> m.except = v, m -> m.except)
                .addValidator(Validators.uniqueInArray())
                .addValidator(ids.getArrayValidator())
                .documentation("Matches every loaded id but these. An empty list matches every id")
                .add()
                .build();
    }

    public boolean accepts(String id) {
        return this.only != null ? contains(this.only, id) : !contains(this.except, id);
    }

    public List<String> getOnly() {
        return this.only != null ? List.of(this.only) : List.of();
    }

    @Override
    public String toString() {
        return this.only != null ? String.join(", ", this.only) : "all except [" + String.join(", ", this.except) + "]";
    }

    private static boolean contains(String[] ids, String id) {
        for (var candidate : ids) {
            if (candidate.equalsIgnoreCase(id)) {
                return true;
            }
        }
        return false;
    }

    private static final class SingleListValidator implements Validator<IdMatch> {
        @Override
        public void accept(IdMatch match, ValidationResults results) {
            if (match == null) {
                return;
            }
            if ((match.only == null) == (match.except == null)) {
                results.fail("Set exactly one of 'Only' and 'Except'");
            } else if (match.only != null && match.only.length == 0) {
                results.fail("'Only' can't be empty");
            }
        }

        @Override
        public void updateSchema(SchemaContext context, Schema target) {
        }
    }
}
