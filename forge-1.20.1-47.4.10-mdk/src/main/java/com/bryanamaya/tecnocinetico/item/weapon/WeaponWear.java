package com.bryanamaya.tecnocinetico.item.weapon;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/**
 * Desgaste de las armas de fuego: nunca se rompen (perderías módulos, cargador y balas). Al llegar a 1 de durabilidad
 * se encasquillan hasta repararlas en el yunque (que conserva su NBT; la reparación de la mesa está desactivada).
 */
public final class WeaponWear {

    private WeaponWear() {}

    public static boolean jammed(ItemStack gun) {
        return gun.isDamageableItem() && gun.getDamageValue() >= gun.getMaxDamage() - 1;
    }

    /** Un disparo de desgaste, sin pasar nunca de 1 de durabilidad. */
    public static void wear(ItemStack gun, ServerPlayer player) {
        if (!jammed(gun)) {
            gun.hurtAndBreak(1, player, p -> {});
        }
    }

    /** Si está encasquillada avisa (sonido seco + mensaje) y devuelve true: no se dispara. */
    public static boolean blockIfJammed(ItemStack gun, ServerPlayer player) {
        if (!jammed(gun)) {
            return false;
        }
        player.displayClientMessage(Component.translatable("message.tecnocinetico.weapon_jammed"), true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.DISPENSER_FAIL,
                SoundSource.PLAYERS, 0.7F, 1.4F);
        player.getCooldowns().addCooldown(gun.getItem(), 10);
        return true;
    }
}
