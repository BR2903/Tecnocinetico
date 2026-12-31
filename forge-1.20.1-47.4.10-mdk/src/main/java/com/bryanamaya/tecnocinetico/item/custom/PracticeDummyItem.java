package com.bryanamaya.tecnocinetico.item.custom;

import com.bryanamaya.tecnocinetico.entity.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Coloca un Maniquí de Práctica mirando a quien lo pone. Solo creativo: sin receta. */
public class PracticeDummyItem extends Item {

    public PracticeDummyItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!(ctx.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        BlockPos at = level.getBlockState(ctx.getClickedPos()).canBeReplaced() ? ctx.getClickedPos() : ctx.getClickedPos().relative(ctx.getClickedFace());
        var dummy = ModEntities.PRACTICE_DUMMY.get().create(level);
        if (dummy == null) {
            return InteractionResult.FAIL;
        }
        dummy.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Math.round((ctx.getRotation() + 180) / 22.5F) * 22.5F, 0);
        if (!level.noCollision(dummy)) {
            return InteractionResult.FAIL;
        }
        level.addFreshEntity(dummy);
        level.playSound(null, at, SoundEvents.ARMOR_STAND_PLACE, SoundSource.BLOCKS, 0.8F, 0.8F);
        if (ctx.getPlayer() == null || !ctx.getPlayer().getAbilities().instabuild) {
            ctx.getItemInHand().shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        for (int i = 0; i < 4; i++) {
            tooltip.add(Component.translatable("tooltip.tecnocinetico.practice_dummy." + i).withStyle(ChatFormatting.GRAY));
        }
    }
}
