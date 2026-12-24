package com.bryanamaya.tecnocinetico.item.weapon;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.custom.KineticRounds;
import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.event.ForgeEventFactory;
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
    public static final double STABILIZER_BONUS = 1.5D;
    /** Daño de cualquier flecha contra las máquinas (etiqueta machines): rebota en el blindaje. */
    public static final float ARROW_VS_MACHINE = 0.5F;

    public CompoundBowItem(Properties properties) {
        super(properties.durability(500));
    }

    /** Ticks hasta el tensado completo (las Poleas de Leva lo bajan a 10). */
    public static int fullDraw(ItemStack bow) {
        return WeaponModule.has(bow, WeaponModule.CAM_PULLEYS) ? 10 : FULL_DRAW;
    }

    /** Tensión de 0 a 1 según los ticks que lleva tensado (para el modelo y el disparo). */
    public static float pull(ItemStack bow, int ticks) {
        return Math.min(1.0F, ticks / (float) fullDraw(bow));
    }

    /** Imprecisión de la flecha (el arco normal, 1; el Visor de Pines la deja en 0,2). */
    public static float inaccuracy(ItemStack bow) {
        return WeaponModule.has(bow, WeaponModule.PIN_SIGHT) ? 0.2F : 1.0F;
    }

    /** Daño base extra de la flecha (el Estabilizador suma 1,5 a tensado completo). */
    public static double damageBonus(ItemStack bow, boolean full) {
        return DAMAGE_BONUS + (full && WeaponModule.has(bow, WeaponModule.STABILIZER) ? STABILIZER_BONUS : 0.0D);
    }

    /**
     * Disparo propio (el del arco normal, con la tensión escalada a {@link #fullDraw}, la imprecisión del visor y el
     * daño extra): el de vainilla no deja cambiar la imprecisión ni sabe qué arco dispara en customArrow.
     */
    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player)) {
            return;
        }
        boolean infinite = player.getAbilities().instabuild
                || EnchantmentHelper.getItemEnchantmentLevel(Enchantments.INFINITY_ARROWS, stack) > 0;
        ItemStack ammo = player.getProjectile(stack);
        int drawn = getUseDuration(stack) - timeLeft;
        drawn = ForgeEventFactory.onArrowLoose(stack, level, player, drawn, !ammo.isEmpty() || infinite);
        if (drawn < 0 || ammo.isEmpty() && !infinite) {
            return;
        }
        if (ammo.isEmpty()) {
            ammo = new ItemStack(Items.ARROW);
        }
        float power = getPowerForTime(Math.round(drawn * 20.0F / fullDraw(stack)));
        if (power < 0.1F) {
            return;
        }
        boolean free = player.getAbilities().instabuild
                || ammo.getItem() instanceof ArrowItem a && a.isInfinite(ammo, stack, player);
        if (!level.isClientSide) {
            ArrowItem arrowItem = (ArrowItem) (ammo.getItem() instanceof ArrowItem ? ammo.getItem() : Items.ARROW);
            AbstractArrow arrow = arrowItem.createArrow(level, ammo, player);
            arrow.setBaseDamage(arrow.getBaseDamage() + damageBonus(stack, power >= 1.0F));
            arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, power * 3.0F, inaccuracy(stack));
            if (power >= 1.0F) {
                arrow.setCritArrow(true);
            }
            int powerEnch = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.POWER_ARROWS, stack);
            if (powerEnch > 0) {
                arrow.setBaseDamage(arrow.getBaseDamage() + powerEnch * 0.5D + 0.5D);
            }
            int punch = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.PUNCH_ARROWS, stack);
            if (punch > 0) {
                arrow.setKnockback(punch);
            }
            if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FLAMING_ARROWS, stack) > 0) {
                arrow.setSecondsOnFire(100);
            }
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(player.getUsedItemHand()));
            if (free || player.getAbilities().instabuild && (ammo.is(Items.SPECTRAL_ARROW) || ammo.is(Items.TIPPED_ARROW))) {
                arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            }
            level.addFreshEntity(arrow);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS,
                1.0F, 1.0F / (level.getRandom().nextFloat() * 0.4F + 1.2F) + power * 0.5F);
        if (!free && !player.getAbilities().instabuild) {
            ammo.shrink(1);
            if (ammo.isEmpty()) {
                player.getInventory().removeItem(ammo);
            }
        }
        player.awardStat(Stats.ITEM_USED.get(this));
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
