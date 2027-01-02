package com.riprod.hexcode.plugins.hexCore.components.utils;

import java.nio.charset.StandardCharsets;

import com.hypixel.hytale.logger.HytaleLogger;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.hexes.codec.HexCodec;
import com.riprod.hexcode.core.common.hexes.codec.HexCodecException;
import com.riprod.hexcode.core.common.hexes.codec.HexCodecV15;
import com.riprod.hexcode.core.common.hexes.component.Hex;
import com.riprod.hexcode.core.common.hexes.utils.HexUtils;
import com.riprod.hexcode.plugins.hexCore.glyphs.utilities.component.ComponentGlyph;

public final class ComponentInstanceUtils {
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private ComponentInstanceUtils() {
    }

    public static boolean fits(String payload) {
        return payload.getBytes(StandardCharsets.UTF_8).length <= HexCodecV15.MAX_SECTION_BYTES;
    }

    public static Glyph create(GlyphAsset asset, String payload, float volatility, float efficiency) {
        var glyph = new Glyph(asset, volatility, efficiency);
        glyph.setPayload(payload);
        return glyph;
    }

    public static Hex collapseToSigil(Hex hex) {
        var entry = hex.getFirstGlyphId() != null ? hex.get(hex.getFirstGlyphId()) : null;
        var asset = GlyphAsset.getAssetMap().getAsset(ComponentGlyph.TYPE);
        if (!hex.hasSigil() || entry == null || asset == null) {
            return hex;
        }
        try {
            var payload = HexCodec.canonicalizeSnapshot(HexUtils.serialize(hex));
            if (!fits(payload)) {
                return hex;
            }
            var collapsed = new Hex(create(asset, payload, entry.getVolatility(), entry.getEfficiency()));
            collapsed.set(hex.getHexId());
            collapsed.setDisplayName(hex.getDisplayName());
            return collapsed;
        } catch (HexCodecException e) {
            LOGGER.atWarning().withCause(e).log("[hexcode] could not collapse hex %s to its sigil", hex.getHexId());
            return hex;
        }
    }
}
