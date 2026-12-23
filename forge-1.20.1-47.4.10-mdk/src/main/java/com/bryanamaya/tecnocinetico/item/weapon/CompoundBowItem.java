package com.bryanamaya.tecnocinetico.item.weapon;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.custom.KineticRounds;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Arco de Poleas (tier 1): arco compuesto de chatarra. Las poleas reducen el esfuerzo: se tensa del todo en
 * {@link #FULL_DRAW} ticks (el normal, 20) y la flecha sale con {@link #DAMAGE_BONUS} más de daño base. Silencioso y
 * con munición barata y recuperable, pero las flechas apenas arañan el blindaje de las máquinas de la IA.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public class CompoundBowItem extends BowItem {

    public static final int FULL_DRAW = 14;
    public static final double DAMAGE_BONUS = 1.0D;
    /** Daño de cualquier flecha contra las máquinas (etiqueta machines): rebota en el blindaje. */
    public static final float ARROW_VS_MACHINE = 0.5F;

    public CompoundBowItem(Properties properties) {
        super(properties.durability(500));
    }

    /** Tensión de 0 a 1 según los ticks que lleva tensado (para el modelo y el disparo). */
    public static float pull(int ticks) {
        return Math.min(1.0F, ticks / (float) FULL_DRAW);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        // el arco normal llega al máximo a los 20 ticks: se escala el tiempo para que aquí baste con FULL_DRAW
        int drawn = getUseDuration(stack) - timeLeft;
        int scaled = Math.round(drawn * 20.0F / FULL_DRAW);
        super.releaseUsing(stack, level, entity, getUseDuration(stack) - scaled);
    }

    @Override
    public AbstractArrow customArrow(AbstractArrow arrow) {
        arrow.setBaseDamage(arrow.getBaseDamage() + DAMAGE_BONUS);
        return arrow;
    }

    @Override
    public int getDefaultProjectileRange() {
        return 20;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(com.bryanamaya.tecnocinetico.item.ModItems.SCRAP_METAL.get());
    }

    @SubscribeEvent
    public static void arrowsVsMachines(LivingHurtEvent event) {
        if (event.getSource().getDirectEntity() instanceof AbstractArrow
                && event.getEntity().getType().is(KineticRounds.MACHINES)) {
            event.setAmount(event.getAmount() * ARROW_VS_MACHINE);
        }
    }
}
