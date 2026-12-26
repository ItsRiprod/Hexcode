package com.riprod.hexcode.plugins.hexCore.glyphs.effects.resonate;

import java.util.List;

import org.joml.Vector3d;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.construct.component.HexEffectsComponent;
import com.riprod.hexcode.core.common.construct.component.HexStatus;
import com.riprod.hexcode.core.common.construct.handler.ConstructHandler;
import com.riprod.hexcode.core.common.construct.registry.ConstructRegistry;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.variables.EntityVar;
import com.riprod.hexcode.core.common.glyphs.variables.HexVar;
import com.riprod.hexcode.plugins.hexCore.glyphs.utils.ConstructSplicer;

public class ResonateGlyph extends GlyphAsset {
    public static final String TYPE = "Resonate";

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        HexVar targetVar = glyph.readSlot(ResonateGlyphSlots.TARGET, hexContext);
        if (!(targetVar instanceof EntityVar entityVar)) {
            EffectsUtils.fail(glyph, hexContext, targetVar, "The target must be a creature");
            return;
        }

        CommandBuffer<EntityStore> accessor = hexContext.getAccessor();

        Ref<EntityStore> ref = entityVar.getRef(accessor);
        if (ref == null || !ref.isValid()) {
            HexExecuter.endBranch(hexContext);
            return;
        }

        HexEffectsComponent construct = accessor.getComponent(ref, HexEffectsComponent.getComponentType());
        List<HexStatus<?>> targets = construct != null ? ConstructSplicer.spliceable(construct) : List.of();
        if (!targets.isEmpty()) {
            resonateConstruct(glyph, hexContext, targets, ref, accessor);
        } else {
            resonateEntity(glyph, hexContext, entityVar, ref, accessor);
        }
    }

    private void resonateConstruct(Glyph glyph, HexContext hexContext,
            List<HexStatus<?>> targets, Ref<EntityStore> ref,
            CommandBuffer<EntityStore> accessor) {

        for (HexStatus<?> target : targets) {
            ConstructHandler<?> handler = ConstructRegistry.get(target.getHandlerId());
            ConstructSplicer.splice(target, handler, hexContext, glyph,
                    ConstructSplicer.ChainMode.APPEND_TAIL,
                    ConstructSplicer.VariablePolicy.PREFER_TARGET,
                    0f);
        }

        Vector3d pos = resolvePosition(ref, accessor);
        if (pos != null)
            EffectsUtils.render(EffectSlot.Hit, this, hexContext, pos, accessor);
        HexExecuter.endBranch(hexContext);
    }

    private void resonateEntity(Glyph glyph, HexContext hexContext, EntityVar target,
            Ref<EntityStore> ref, CommandBuffer<EntityStore> accessor) {

        EntityStatMap targetStats = accessor.getComponent(ref, EntityStatMap.getComponentType());
        if (targetStats == null) {
            EffectsUtils.fail(glyph, hexContext, target, "Nothing here to resonate with");
            return;
        }

        Vector3d pos = resolvePosition(ref, accessor);
        if (pos != null)
            EffectsUtils.render(EffectSlot.Hit, this, hexContext, pos, accessor);
        HexExecuter.endBranch(hexContext);
    }

    private Vector3d resolvePosition(Ref<EntityStore> ref, CommandBuffer<EntityStore> accessor) {
        TransformComponent tc = accessor.getComponent(ref, TransformComponent.getComponentType());
        return tc != null ? tc.getPosition() : null;
    }
}
