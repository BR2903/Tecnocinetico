package com.bryanamaya.tecnocinetico.item.weapon;

import com.bryanamaya.tecnocinetico.particle.ModParticles;
import com.bryanamaya.tecnocinetico.rules.FriendlyFire;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Guantes Cinéticos (tier 2, cuerpo a cuerpo): puñetazos muy rápidos (6 de daño, 3 por segundo). Cada golpe carga los
 * pistones (máx. 6); con la carga llena, clic derecho da un Golpe de Pistón al enemigo de delante: 16 de daño y lo lanza.
 * No es una espada a propósito: sin barrido, y los mods de animaciones no le ponen tajos.
 */
public class KineticGlovesItem extends TieredItem {

    public static final int MAX_CHARGE = 6;
    public static final float PISTON_DAMAGE = 16.0F;
    private static final String TAG = "GloveCharge";
    private static final double REACH = 4.0;

    private final Multimap<Attribute, AttributeModifier> attributes = ImmutableMultimap.of(
            Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", 5.0, AttributeModifier.Operation.ADDITION),
            Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", -1.0, AttributeModifier.Operation.ADDITION));

    public KineticGlovesItem(Properties properties) {
        super(KineticBladeItem.INERCITA, properties);
    }

    public static int charge(ItemStack s) {
        return s.getTag() == null ? 0 : s.getTag().getInt(TAG);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        return slot == EquipmentSlot.MAINHAND ? attributes : super.getAttributeModifiers(slot, stack);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.getOrCreateTag().putInt(TAG, Math.min(MAX_CHARGE, charge(stack) + 1));
        // 3 golpes/s: la inmunidad normal tras un golpe (medio segundo) se comería uno de cada dos
        target.invulnerableTime = Math.min(target.invulnerableTime, 15);
        stack.hurtAndBreak(1, attacker, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }

    /** El enemigo más cercano delante de los puños, o null. */
    @Nullable
    private static LivingEntity inFront(Player player) {
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity t : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(REACH),
                t -> t != player && t.isAlive() && !t.isSpectator() && t.isPickable() && !player.isPassengerOfSameVehicle(t))) {
            var box = t.getBoundingBox();
            boolean aimed = box.inflate(0.3).clip(eye, eye.add(look.scale(REACH))).isPresent();
            Vec3 to = box.getCenter().subtract(eye);
            double dist = Math.sqrt(box.distanceToSqr(eye));
            if (dist > REACH || !aimed && to.normalize().dot(look) < 0.82 || !player.hasLineOfSight(t)) {
                continue;
            }
            if (aimed) {
                dist -= REACH;                                                          // el apuntado, antes que los de al lado
            }
            if (dist < bestDist) {
                best = t;
                bestDist = dist;
            }
        }
        return best;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || charge(stack) < MAX_CHARGE) {
            return InteractionResultHolder.pass(stack);
        }
        LivingEntity target = inFront(player);
        if (target == null || FriendlyFire.blocks(player, target)) {
            return InteractionResultHolder.pass(stack);                                 // sin nadie delante no gasta la carga
        }
        if (level instanceof ServerLevel server) {
            stack.getOrCreateTag().putInt(TAG, 0);
            Vec3 look = player.getLookAngle(), at = target.getBoundingBox().getCenter();
            target.invulnerableTime = 0;
            if (target.hurt(level.damageSources().playerAttack(player), PISTON_DAMAGE)) {
                target.knockback(1.8, -look.x, -look.z);
                double resist = 1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
                if (resist > 0) {
                    target.push(0, 0.25 * resist, 0);
                    target.hurtMarked = true;
                }
            }
            Vec3 hit = at.subtract(look.scale(target.getBbWidth() * 0.5));
            server.sendParticles(ModParticles.KINETIC_BURST.get(), hit.x, hit.y, hit.z, 1, 0, 0, 0, 0);
            server.sendParticles(ModParticles.KINETIC_SPARK.get(), hit.x, hit.y, hit.z, 14, 0.2, 0.2, 0.2, 0.15);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 0.8F, 1.5F);
            level.playSound(null, hit.x, hit.y, hit.z, SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.2F, 0.7F);
            stack.hurtAndBreak(3, player, p -> p.broadcastBreakEvent(hand));
            player.getCooldowns().addCooldown(this, 15);
        }
        player.swing(hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment.category == EnchantmentCategory.WEAPON && enchantment != Enchantments.SWEEPING_EDGE
                || super.canApplyAtEnchantingTable(stack, enchantment);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !newStack.is(oldStack.getItem());
    }

    @Override
    public boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {
        return !newStack.is(oldStack.getItem());
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return charge(stack) > 0 || stack.isDamaged();
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return charge(stack) > 0 ? Math.round(13.0F * charge(stack) / MAX_CHARGE) : super.getBarWidth(stack);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return charge(stack) > 0 ? (charge(stack) >= MAX_CHARGE ? 0xB4F8FF : 0x46E3F5) : super.getBarColor(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.tecnocinetico.kinetic_blade", charge(stack), MAX_CHARGE).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.tecnocinetico.kinetic_gloves.desc").withStyle(ChatFormatting.DARK_GRAY));
    }
}
