package com.riprod.hexcode.core.common.pedestal.registries;

import javax.annotation.Nonnull;

import com.hypixel.hytale.codec.schema.SchemaContext;
import com.hypixel.hytale.codec.schema.config.Schema;
import com.hypixel.hytale.codec.validation.ValidationResults;
import com.hypixel.hytale.codec.validation.Validator;

public final class PedestalContextKeyValidator implements Validator<String> {

    public static final PedestalContextKeyValidator INSTANCE = new PedestalContextKeyValidator();

    private PedestalContextKeyValidator() {
    }

    @Override
    public void accept(String key, @Nonnull ValidationResults results) {
        if (PedestalContextRegistry.get(key) == null) {
            results.fail("Unknown pedestal context '" + key + "'. Registered: "
                    + String.join(", ", PedestalContextRegistry.getAll().keySet()));
        }
    }

    @Override
    public void updateSchema(SchemaContext context, @Nonnull Schema target) {
        target.setDescription("Must match a registered hexcode pedestal context (HexcodePedestalContexts).");
    }
}
