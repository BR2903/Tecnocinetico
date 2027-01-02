package com.bryanamaya.tecnocinetico.item.weapon;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.gear.TacticalGear;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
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
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * Pica de Varilla (tier 1, cuerpo a cuerpo): mantiene la distancia. Llega a 4,5 bloques, hace 8 de daño (1,25 golpes/s) y
 * cada golpe con el brazo recuperado empuja; a menos de {@link #CLOSE} bloques solo hace la mitad y no empuja. Se repara con
 * Chatarra. No es una espada a propósito: sin barrido. Todo se decide en el servidor.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public class RebarPikeItem extends TieredItem {

    public static final float DAMAGE = 8.0F, CLOSE_FACTOR = 0.5F;
    /** Distancia (de los ojos al cuerpo del enemigo) por debajo de la cual la punta ya ha pasado de largo. */
    public static final double REACH_BONUS = 1.5, CLOSE = 2.0, PUSH = 0.7;
    /** Fuerza mínima del golpe (0-1, recuperación del ataque) para que empuje: pulsar sin parar no los mantiene lejos. */
    private static final float FULL_SWING = 0.9F;

    private final Multimap<Attribute, AttributeModifier> attributes = ImmutableMultimap.of(
            Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", DAMAGE - 1, AttributeModifier.Operation.ADDITION),
            Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", -2.75, AttributeModifier.Operation.ADDITION),
            ForgeMod.ENTITY_REACH.get(), new AttributeModifier(UUID.fromString("b1d5c0de-3a52-4f6b-9a17-6e0f2c9d4a31"), "Weapon modifier", REACH_BONUS,
                    AttributeModifier.Operation.ADDITION));

    public RebarPikeItem(Properties properties) {
        super(MacheteItem.SCRAP, properties);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        return slot == EquipmentSlot.MAINHAND ? attributes : super.getAttributeModifiers(slot, stack);
    }

    public static boolean close(LivingEntity attacker, Entity target) {
        return target.getBoundingBox().distanceToSqr(attacker.getEyePosition()) < CLOSE * CLOSE;
    }

    /** Justo antes del golpe: después, Minecraft ya ha reiniciado la recuperación del ataque. */
    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        if (!player.level().isClientSide) {
            float swing = player.getAttackStrengthScale(0.5F);
            TacticalGear.of(player).ifPresent(g -> g.pikeSwing = swing);
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent event) {
        if (event.getSource().is(DamageTypes.PLAYER_ATTACK) && event.getSource().getDirectEntity() instanceof Player p
                && p.getMainHandItem().getItem() instanceof RebarPikeItem && close(p, event.getEntity())) {
            event.setAmount(event.getAmount() * CLOSE_FACTOR);
        }
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        if (!(attacker.level() instanceof ServerLevel level)) {
            return true;
        }
        if (close(attacker, target)) {
            level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.PLAYER_ATTACK_WEAK, SoundSource.PLAYERS, 1.0F, 0.7F);
            return true;
        }
        boolean full = !(attacker instanceof Player p) || TacticalGear.of(p).map(g -> g.pikeSwing >= FULL_SWING).orElse(true);
        if (full) {
            target.knockback(PUSH, attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
            target.hurtMarked = true;
            level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.6), target.getZ(), 8, 0.15, 0.2, 0.15, 0.25);
            level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 0.8F, 0.8F);
        }
        return true;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment.category == EnchantmentCategory.WEAPON && enchantment != Enchantments.SWEEPING_EDGE
                || super.canApplyAtEnchantingTable(stack, enchantment);
    }

    @Override
    public boolean canAttackBlock(net.minecraft.world.level.block.state.BlockState state, Level level, net.minecraft.core.BlockPos pos, Player player) {
        return !player.isCreative();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.tecnocinetico.rebar_pike.desc").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new com.bryanamaya.tecnocinetico.client.PikeClientExtensions());
    }
}
