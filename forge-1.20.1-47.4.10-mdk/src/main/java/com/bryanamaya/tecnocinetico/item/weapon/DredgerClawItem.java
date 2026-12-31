package com.bryanamaya.tecnocinetico.item.weapon;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.rules.FriendlyFire;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * Garra de la Draga (arma única: solo la suelta la Draga, una por jugador). Golpe lento y muy fuerte; con clic derecho agarra
 * al mob de delante y lo sujeta como escudo (lo que venga de frente le da a él) hasta {@link #HOLD} ticks; otro clic derecho, o
 * golpear, lo lanza y hiere a quien pille. Ni jefes, ni máquinas ancladas, ni jugadores.
 * <p>Todo el estado va en el propio objeto (quién está agarrado, quién va por el aire) y lo mueve {@link #inventoryTick}: lo
 * decide el servidor; el cliente solo coloca al agarrado en el mismo sitio para que no se vea a saltos.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public class DredgerClawItem extends Item {

    public static final float DAMAGE = 18.0F, THROW_DAMAGE = 16.0F, SQUEEZE = 2.0F;
    public static final int HOLD = 200, COOLDOWN = 60, FLIGHT = 40;
    private static final double REACH = 4.5, THROW = 1.7;
    private static final String HELD = "ClawHeld", HELD_ID = "ClawHeldId", UNTIL = "ClawUntil", THROWN = "ClawThrown", LANDS = "ClawLands";
    /** En el mob agarrado: hasta cuándo no puede atacar. Es una hora, no un interruptor: caduca solo si algo sale mal. */
    private static final String PINNED = "TecnoClawPinned";

    private final Multimap<Attribute, AttributeModifier> attributes = ImmutableMultimap.of(
            Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", DAMAGE - 1, AttributeModifier.Operation.ADDITION),
            Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", -3.0, AttributeModifier.Operation.ADDITION),
            Attributes.ATTACK_KNOCKBACK, new AttributeModifier(UUID.fromString("7a1a4c52-5d0e-4f0b-9f63-0c1b8a4a0d11"), "Weapon modifier", 1.0, AttributeModifier.Operation.ADDITION));

    public DredgerClawItem(Properties properties) {
        super(properties);
    }

    // ------------------------------------------------------------------ estado

    public static boolean holding(ItemStack s) {
        return s.getItem() instanceof DredgerClawItem && s.getTag() != null && s.getTag().hasUUID(HELD);
    }

    /** Este mob no puede atacar a nadie hasta ese tick (también lo usa la burbuja del Emisor de Vacío). */
    public static void pin(Mob m, long until) {
        m.getPersistentData().putLong(PINNED, until);
    }

    @Nullable
    private static LivingEntity byId(ServerLevel level, ItemStack s, String key) {
        return s.getTag() != null && s.getTag().hasUUID(key) && level.getEntity(s.getTag().getUUID(key)) instanceof LivingEntity e && e.isAlive() ? e : null;
    }

    /** Se puede agarrar: mobs vivos, de tamaño razonable y que retroceden con los golpes (jefes y torretas no). */
    public static boolean grabbable(Player p, LivingEntity t) {
        return t instanceof Mob && !(t instanceof net.minecraft.world.entity.TamableAnimal pet && pet.isTame()) && t.isAlive() && t.canChangeDimensions() && t.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < 1.0D
                && t.getBbWidth() <= 2.0F && t.getBbHeight() <= 3.2F && !t.isPassenger() && !FriendlyFire.blocks(p, t);
    }

    private static void drop(ItemStack s) {
        if (s.getTag() != null) {
            s.getTag().remove(HELD);
            s.getTag().remove(HELD_ID);
            s.getTag().remove(UNTIL);
        }
    }

    /** Suelta lo agarrado sin lanzarlo. */
    private void release(Player p, ItemStack s) {
        drop(s);
        p.getCooldowns().addCooldown(this, COOLDOWN);
        p.level().playSound(null, p.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.0F, 0.7F);
    }

    /** Dónde va el agarrado: delante de la garra, sin meterlo en una pared. */
    private static Vec3 spot(Player p, LivingEntity e) {
        Vec3 look = p.getLookAngle(), eye = p.getEyePosition();
        double far = 1.5 + e.getBbWidth() / 2;
        for (double d = far; d > 0.6; d -= 0.3) {
            Vec3 at = eye.add(look.scale(d)).add(0, -0.25 - e.getBbHeight() / 2, 0);
            if (p.level().noCollision(e, e.getDimensions(e.getPose()).makeBoundingBox(at).deflate(0.05))) {
                return at;
            }
        }
        return e.position();
    }

    // ------------------------------------------------------------------ agarrar y lanzar

    @Nullable
    private static LivingEntity inFront(Player p) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        LivingEntity best = null;
        double score = Double.MAX_VALUE;
        for (LivingEntity t : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(REACH), t -> t != p && grabbable(p, t))) {
            var box = t.getBoundingBox();
            double dist = Math.sqrt(box.distanceToSqr(eye));
            boolean aimed = box.inflate(0.3).clip(eye, eye.add(look.scale(REACH))).isPresent();
            if (dist > REACH || !aimed && box.getCenter().subtract(eye).normalize().dot(look) < 0.85 || !p.hasLineOfSight(t)) {
                continue;
            }
            dist -= aimed ? REACH : 0;                                                  // el apuntado, antes que los de al lado
            if (dist < score) {
                score = dist;
                best = t;
            }
        }
        return best;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.pass(s);
        }
        if (holding(s)) {
            if (level instanceof ServerLevel server) {
                hurl(server, p, s);
            }
            p.swing(hand);
            return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
        }
        LivingEntity t = inFront(p);
        if (t == null) {
            return InteractionResultHolder.pass(s);
        }
        if (level instanceof ServerLevel server) {
            t.stopRiding();
            t.ejectPassengers();
            s.getOrCreateTag().putUUID(HELD, t.getUUID());
            s.getTag().putInt(HELD_ID, t.getId());
            s.getTag().putLong(UNTIL, server.getGameTime() + HOLD);
            t.getPersistentData().putLong(PINNED, server.getGameTime() + 5);
            s.hurtAndBreak(1, p, x -> x.broadcastBreakEvent(hand));
            server.playSound(null, p.blockPosition(), SoundEvents.PISTON_CONTRACT, SoundSource.PLAYERS, 1.0F, 0.6F);
            server.playSound(null, p.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.5F, 0.6F);
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    private void hurl(ServerLevel server, Player p, ItemStack s) {
        LivingEntity e = byId(server, s, HELD);
        drop(s);
        p.getCooldowns().addCooldown(this, COOLDOWN);
        if (e == null) {
            return;
        }
        e.setDeltaMovement(p.getLookAngle().scale(THROW).add(0, 0.15, 0));
        e.hurtMarked = true;
        s.getOrCreateTag().putUUID(THROWN, e.getUUID());
        s.getTag().putLong(LANDS, server.getGameTime() + FLIGHT);
        server.playSound(null, p.blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 1.2F, 0.6F);
        server.playSound(null, p.blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.PLAYERS, 1.0F, 0.7F);
    }

    /** Golpear con algo agarrado también lo lanza (la garra está ocupada). */
    @Override
    public boolean onLeftClickEntity(ItemStack s, Player p, Entity target) {
        if (!holding(s)) {
            return false;
        }
        if (p.level() instanceof ServerLevel server) {
            hurl(server, p, s);
        }
        return true;
    }

    // ------------------------------------------------------------------ cada tick

    @Override
    public void inventoryTick(ItemStack s, Level level, Entity owner, int slot, boolean selected) {
        if (s.getTag() == null || !(owner instanceof Player p)) {
            return;
        }
        if (!(level instanceof ServerLevel server)) {
            if (selected && holding(s) && level.getEntity(s.getTag().getInt(HELD_ID)) instanceof LivingEntity e) {
                Vec3 at = spot(p, e);
                e.setPos(at.x, at.y, at.z);
                e.lerpTo(at.x, at.y, at.z, p.getYRot() + 180, 0, 1, false);
                e.setDeltaMovement(Vec3.ZERO);
            }
            return;
        }
        if (holding(s)) {
            hold(server, p, s, selected);
        }
        if (s.getTag().hasUUID(THROWN)) {
            fly(server, p, s);
        }
    }

    private void hold(ServerLevel server, Player p, ItemStack s, boolean selected) {
        LivingEntity e = byId(server, s, HELD);
        long left = s.getTag().getLong(UNTIL) - server.getGameTime();
        if (e == null || !selected || left <= 0 || left > HOLD || !p.isAlive() || p.isSpectator() || e.distanceToSqr(p) > 64) {
            release(p, s);                                                              // murió, se teletransportó o cambiaste de arma
            return;
        }
        Vec3 at = spot(p, e);
        e.setPos(at.x, at.y, at.z);
        e.setYRot(p.getYRot() + 180);
        e.setDeltaMovement(Vec3.ZERO);
        e.fallDistance = 0;
        if (e instanceof Mob m) {
            m.getNavigation().stop();
        }
        e.getPersistentData().putLong(PINNED, server.getGameTime() + 5);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 0, false, false, false));
        if (left % 20 == 0) {                                                           // aprieta
            e.hurt(p.damageSources().playerAttack(p), SQUEEZE);
            server.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY(0.5), e.getZ(), 5, 0.3, 0.3, 0.3, 0.1);
        }
    }

    /** El lanzado: hiere a quien toque y a sí mismo, o solo a sí mismo si da contra una pared o el suelo. */
    private void fly(ServerLevel server, Player p, ItemStack s) {
        LivingEntity e = byId(server, s, THROWN);
        long left = s.getTag().getLong(LANDS) - server.getGameTime();
        if (e == null || left <= 0 || left > FLIGHT) {
            s.getTag().remove(THROWN);
            s.getTag().remove(LANDS);
            return;
        }
        List<LivingEntity> hit = server.getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(0.6).expandTowards(e.getDeltaMovement()),
                t -> t != e && t != p && t.isAlive() && !t.isSpectator() && !FriendlyFire.blocks(p, t));
        boolean wall = left < FLIGHT - 2 && (e.horizontalCollision || e.verticalCollision);
        if (hit.isEmpty() && !wall) {
            return;
        }
        s.getTag().remove(THROWN);
        s.getTag().remove(LANDS);
        DamageSource src = p.damageSources().playerAttack(p);
        Vec3 push = e.getDeltaMovement();
        for (LivingEntity t : hit) {
            t.invulnerableTime = 0;
            if (t.hurt(src, THROW_DAMAGE)) {
                t.knockback(1.2, -push.x, -push.z);
            }
        }
        e.invulnerableTime = 0;
        e.hurt(src, hit.isEmpty() ? THROW_DAMAGE / 2 : THROW_DAMAGE);
        server.sendParticles(ParticleTypes.EXPLOSION, e.getX(), e.getY(0.5), e.getZ(), 1, 0, 0, 0, 0);
        server.playSound(null, e.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.8F, 0.7F);
    }

    // ------------------------------------------------------------------ escudo

    @SubscribeEvent
    public static void attacked(LivingAttackEvent event) {
        DamageSource src = event.getSource();
        long now = event.getEntity().level().getGameTime();
        if (src.getEntity() instanceof Mob m && m.getPersistentData().getLong(PINNED) > now) {
            event.setCanceled(true);                                                    // agarrado no puede atacar a nadie
            return;
        }
        if (!(event.getEntity() instanceof Player p) || !(p.level() instanceof ServerLevel server) || !holding(p.getMainHandItem())) {
            return;
        }
        LivingEntity shield = byId(server, p.getMainHandItem(), HELD);
        Vec3 from = src.getSourcePosition();
        if (shield == null || from == null || src.getEntity() == p) {
            return;
        }
        Vec3 to = from.subtract(p.getEyePosition()), look = p.getLookAngle();
        if (to.multiply(1, 0, 1).normalize().dot(look.multiply(1, 0, 1).normalize()) < 0.35) {
            return;                                                                     // por la espalda o de lado no tapa
        }
        event.setCanceled(true);
        shield.invulnerableTime = 0;
        shield.hurt(src, event.getAmount());
        server.playSound(null, p.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.8F, 0.7F);
    }

    // ------------------------------------------------------------------ objeto

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        return slot == EquipmentSlot.MAINHAND ? attributes : super.getAttributeModifiers(slot, stack);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        if (target.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.6), target.getZ(), 12, 0.3, 0.3, 0.3, 0.3);
            server.playSound(null, target.blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.PLAYERS, 1.0F, 0.6F);
        }
        return true;
    }

    @Override
    public boolean onDroppedByPlayer(ItemStack s, Player player) {
        drop(s);
        return true;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack with) {
        return with.is(ModItems.INERCITA_PLATE.get());
    }

    @Override
    public int getEnchantmentValue() {
        return 12;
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
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !newStack.is(oldStack.getItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.tecnocinetico.dredger_claw.desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.tecnocinetico.dredger_claw.source").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new com.bryanamaya.tecnocinetico.client.DredgerClawClientExtensions());
    }
}
