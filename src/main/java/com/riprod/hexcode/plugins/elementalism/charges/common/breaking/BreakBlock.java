package com.riprod.hexcode.plugins.elementalism.charges.common.breaking;

import java.util.Arrays;
import java.util.Objects;
import java.util.Set;

import javax.annotation.Nullable;

import org.joml.Vector3i;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.asset.type.item.config.ItemTool;
import com.hypixel.hytale.server.core.modules.blockhealth.BlockHealth;
import com.hypixel.hytale.server.core.modules.blockhealth.BlockHealthSection;
import com.hypixel.hytale.server.core.modules.interaction.BlockHarvestUtils;
import com.hypixel.hytale.server.core.universe.world.SetBlockSettings;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.protection.BlockAction;
import com.riprod.hexcode.core.common.protection.HexProtection;
import com.riprod.hexcode.plugins.elementalism.charges.StageBlock;
import com.riprod.hexcode.utils.BlockAccess;
import com.riprod.hexcode.utils.BlockUtils;

public class BreakBlock extends StageBlock {
    public static final String TYPE = "Break";
    public static final BuilderCodec<BreakBlock> CODEC;

    private float blockDamage = 1f;
    private float radius = 0f;
    private Set<String> shatters = Set.of();
    @Nullable
    private ItemTool itemTool;

    @Override
    public boolean apply(Vector3i block, HexContext ctx, CommandBuffer<EntityStore> buffer, Runnable settled) {
        var cursor = new BlockAccess.Cursor(buffer.getExternalData().getWorld());
        var changed = false;
        for (var position : BlockUtils.blocksInSphere(cursor.world(), block, this.radius)) {
            changed |= damage(cursor, new Vector3i(position), ctx, buffer);
        }
        if (changed) {
            settled.run();
        }
        return changed;
    }

    private boolean damage(BlockAccess.Cursor cursor, Vector3i position, HexContext ctx,
            CommandBuffer<EntityStore> buffer) {
        var blockType = cursor.blockType(position);
        if (!BlockUtils.isBreakable(blockType)) {
            return false;
        }
        var shattered = blockType.getGroup() != null && this.shatters.contains(blockType.getGroup());
        var caster = ctx.getRootRef();
        if (!shattered && !isHarmedByTool(blockType)
                || !HexProtection.canModifyBlock(cursor.world(), caster, buffer, position, BlockAction.BREAK)) {
            return false;
        }
        cursor.set(position);
        if (cursor.sectionRef() == null) {
            return false;
        }
        if (shattered) {
            return BlockUtils.damageBlock(cursor, caster, buffer, BlockHealth.FULL_HEALTH);
        }
        var chunkStore = cursor.chunkStore().getStore();
        var blockHealth = chunkStore.getComponent(cursor.sectionRef(), BlockHealthSection.getComponentType());
        var before = blockHealth.getHealth(position.x, position.y, position.z);
        return BlockHarvestUtils.performBlockDamage(caster.isValid() ? caster : null, null, position, null,
                this.itemTool, null, false, this.blockDamage, SetBlockSettings.NONE, false, cursor.sectionRef(),
                buffer, chunkStore)
                || blockHealth.getHealth(position.x, position.y, position.z) < before;
    }

    private boolean isHarmedByTool(BlockType blockType) {
        var gathering = blockType.getGathering();
        if (gathering.isSoft() || this.itemTool == null) {
            return true;
        }
        var specs = this.itemTool.getSpecs();
        return specs != null && Arrays.stream(specs)
                .anyMatch(spec -> Objects.equals(spec.getGatherType(), gathering.getBreaking().getGatherType()));
    }

    static {
        CODEC = BuilderCodec.builder(BreakBlock.class, BreakBlock::new)
                .<Float>append(new KeyedCodec<>("BlockDamage", Codec.FLOAT),
                        (b, v) -> b.blockDamage = v, b -> b.blockDamage)
                .addValidator(Validators.greaterThan(0.0f))
                .documentation("Scale on the power of the tool. Soft blocks such as foliage break in one hit")
                .add()
                .<Float>append(new KeyedCodec<>("Radius", Codec.FLOAT),
                        (b, v) -> b.radius = v, b -> b.radius)
                .addValidator(Validators.min(0.0f))
                .documentation("Radius in blocks around the target. 0 damages only the target block")
                .add()
                .append(new KeyedCodec<>("Shatters", Codec.STRING_ARRAY),
                        (b, v) -> b.shatters = Set.copyOf(Arrays.asList(v)), b -> b.shatters.toArray(String[]::new))
                .addValidator(Validators.nonNull())
                .documentation("Block groups that break in one hit and drop, whatever the tool")
                .add()
                .append(new KeyedCodec<>("ItemTool", ItemTool.CODEC),
                        (b, v) -> b.itemTool = v, b -> b.itemTool)
                .documentation("Tool used on the blocks. When unset each gather type uses its default spec, with empty Specs only soft blocks break")
                .add()
                .build();
    }
}
