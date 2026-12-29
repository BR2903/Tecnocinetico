package com.bryanamaya.tecnocinetico.item.custom;

import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.ship.CoreFighterEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** Caza del Núcleo (objeto): clic derecho en el suelo para desplegar la nave. Sin receta por ahora. */
public class CoreFighterItem extends Item {

    public CoreFighterItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        CoreFighterEntity ship = ModEntities.CORE_FIGHTER.get().create(level);
        if (ship == null) {
            return InteractionResult.FAIL;
        }
        Vec3 at = ctx.getClickLocation();
        ship.moveTo(at.x, at.y + 0.1, at.z, ctx.getPlayer() != null ? ctx.getPlayer().getYRot() : 0.0F, 0.0F);
        if (!level.noCollision(ship, ship.getBoundingBox())) {
            return InteractionResult.FAIL;                                        // no cabe aquí
        }
        if (ctx.getItemInHand().getTag() != null && ctx.getItemInHand().getTag().getBoolean("NetherDrive")) {
            ship.setNetherDrive(true);
        }
        if (ctx.getItemInHand().getTag() != null && ctx.getItemInHand().getTag().getBoolean("EndDrive")) {
            ship.setEndDrive(true);
        }
        if (ctx.getItemInHand().getTag() != null && ctx.getItemInHand().getTag().contains("Health")) {
            ship.setHealth(ctx.getItemInHand().getTag().getFloat("Health"));     // restos de una nave destruida
        }
        level.addFreshEntity(ship);
        if (ctx.getPlayer() == null || !ctx.getPlayer().getAbilities().instabuild) {
            ctx.getItemInHand().shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.tecnocinetico.core_fighter").withStyle(ChatFormatting.GRAY));
        if (stack.getTag() != null && stack.getTag().contains("Health")) {
            tooltip.add(Component.translatable("tooltip.tecnocinetico.core_fighter_wreck", Math.round(stack.getTag().getFloat("Health")),
                    Math.round(com.bryanamaya.tecnocinetico.entity.ship.CoreFighterEntity.MAX_HEALTH)).withStyle(ChatFormatting.RED));
        }
        if (stack.getTag() != null && stack.getTag().getBoolean("NetherDrive")) {
            tooltip.add(Component.translatable("tooltip.tecnocinetico.core_fighter_nether").withStyle(ChatFormatting.GOLD));
        }
        if (stack.getTag() != null && stack.getTag().getBoolean("EndDrive")) {
            tooltip.add(Component.translatable("tooltip.tecnocinetico.core_fighter_end").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        tooltip.add(Component.translatable("tooltip.tecnocinetico.core_fighter_keys").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.tecnocinetico.core_fighter_gunner").withStyle(ChatFormatting.DARK_GRAY));
    }
}
