package com.bryanamaya.tecnocinetico.gear;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingBreatheEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Tanque de Oxígeno (espalda, lo suelta la Draga): {@link #SECONDS} segundos de aire bajo el agua. No gasta nada: se
 * llena solo en cuanto se respira aire (superficie o una bolsa de aire). El evento de respirar corre en cliente y servidor.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public class OxygenTankItem extends GadgetItem {

    public static final int SECONDS = 300;
    /** Aire que recupera cada medio segundo fuera del agua (lleno en 30 s). */
    private static final int REFILL = 5;

    public OxygenTankItem(Properties properties) {
        super(TacticalGear.BACK, SECONDS + 1, "tooltip.tecnocinetico.oxygen_tank", properties);
    }

    private static boolean supplies(Player p, TacticalGear g) {
        ItemStack tank = g.active(p, TacticalGear.BACK);
        return tank.is(ModItems.OXYGEN_TANK.get()) && hasCharge(tank);
    }

    @SubscribeEvent
    public static void breathe(LivingBreatheEvent event) {
        if (!event.canBreathe() && event.getEntity() instanceof Player p && p.isEyeInFluid(FluidTags.WATER)
                && TacticalGear.of(p).map(g -> supplies(p, g)).orElse(false)) {
            event.setCanBreathe(true);
            event.setCanRefillAir(true);
        }
    }

    /** Gasta o llena el tanque (servidor, cada tick). */
    static void serverTick(Player p, TacticalGear g) {
        ItemStack tank = g.get(TacticalGear.BACK);
        if (!tank.is(ModItems.OXYGEN_TANK.get())) {
            return;
        }
        if (p.isEyeInFluid(FluidTags.WATER)) {
            if (p.tickCount % 20 == 0 && supplies(p, g) && !p.getAbilities().invulnerable
                    && !net.minecraft.world.effect.MobEffectUtil.hasWaterBreathing(p)) {
                drain(tank, 1);
                if (p.tickCount % 60 == 0 && p.level() instanceof net.minecraft.server.level.ServerLevel server) {   // suelta el aire por la boquilla
                    var at = p.getEyePosition().add(p.getLookAngle().scale(0.4));
                    server.sendParticles(net.minecraft.core.particles.ParticleTypes.BUBBLE_COLUMN_UP, at.x, at.y - 0.15, at.z, 6, 0.08, 0.05, 0.08, 0.02);
                }
                g.setChanged();
            }
        } else if (tank.getDamageValue() > 0 && p.tickCount % 10 == 0) {
            tank.setDamageValue(Math.max(0, tank.getDamageValue() - REFILL));
            g.setChanged();
        }
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xE8E4D4;                                                              // aire: ni batería ni combustible
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int left = stack.getMaxDamage() - 1 - stack.getDamageValue();
        tooltip.add(Component.translatable("tooltip.tecnocinetico.oxygen_tank").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.tecnocinetico.oxygen_left", String.format("%d:%02d", left / 60, left % 60))
                .withStyle(left > 0 ? ChatFormatting.WHITE : ChatFormatting.RED));
        tooltip.add(Component.translatable("tooltip.tecnocinetico.gadget_slot." + TacticalGear.slotName(TacticalGear.BACK)).withStyle(ChatFormatting.DARK_GRAY));
    }
}
