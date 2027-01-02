package com.bryanamaya.tecnocinetico.item.weapon;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.gear.ExoMeleeEvents;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.rules.FriendlyFire;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Escudo Hidráulico (tier 3, cuerpo a cuerpo, en la otra mano). Cubre de frente como un escudo y cada golpe parado sube la presión de
 * los pistones (lo mismo que habría dolido, hasta {@link #MAX_PRESSURE}); al soltar el clic, la placa sale disparada y devuelve esa
 * presión a todos los enemigos de delante. Sin golpes no hay presión, y sin presión no hay empujón. La presión se escapa sola si pasa
 * un rato sin cubrirse. No se puede levantar con armas de dos manos. Todo se decide en el servidor; la presión va en el NBT.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public class HydraulicShieldItem extends ShieldItem {

    public static final int DURABILITY = 1500, MAX_PRESSURE = 40, COOLDOWN = 20, PUSH_TICKS = 8;
    /** Presión mínima para el empujón, su daño fijo (se suma a la presión) y su alcance. */
    public static final float MIN_PRESSURE = 3, BASE_DAMAGE = 4;
    public static final double RANGE = 4.5, CONE = 0.4;
    private static final int HOLD_TICKS = 100;
    private static final String PRESSURE = "Pressure", HIT_AT = "HitAt", PUSH_AT = "PushAt";
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "hydraulic_shove"));

    public HydraulicShieldItem(Properties properties) {
        super(properties.durability(DURABILITY));
    }

    public static float pressure(ItemStack s) {
        return s.getTag() == null ? 0 : s.getTag().getFloat(PRESSURE);
    }

    /** Ticks desde el último empujón (enorme si no hay): lo usan las animaciones de todos los clientes. */
    public static float sincePush(ItemStack s, Level level, float partial) {
        if (s.getTag() == null || !s.getTag().contains(PUSH_AT)) {
            return 1000;
        }
        float t = level.getGameTime() - s.getTag().getLong(PUSH_AT) + partial;
        return t < -2 || t > 1000 ? 1000 : Math.max(0, t);
    }

    /** Armas y herramientas que ocupan las dos manos: con ellas el escudo ni se levanta ni se ve en primera persona. */
    public static boolean needsBothHands(ItemStack main) {
        if (main.is(ModItems.CHAINSAW.get()) || main.is(ModItems.KINETIC_GLOVES.get()) || main.is(ModItems.KINETIC_HAMMER.get())
                || main.is(ModItems.GRENADE.get()) || main.is(ModItems.KINETIC_GRENADE.get())) {
            return true;
        }
        if (WeaponTiers.melee(main)) {
            return false;
        }
        for (int t = 1; t <= WeaponTiers.MAX; t++) {
            if (WeaponTiers.of(t).contains(main.getItem())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (hand == InteractionHand.OFF_HAND && needsBothHands(player.getMainHandItem())) {
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        }
        return super.use(level, player, hand);
    }

    /** Cada golpe parado carga los pistones. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlock(ShieldBlockEvent event) {
        LivingEntity e = event.getEntity();
        ItemStack s = e.getUseItem();
        if (e.level().isClientSide || event.getBlockedDamage() <= 0 || !(s.getItem() instanceof HydraulicShieldItem)) {
            return;
        }
        float before = pressure(s), now = Math.min(MAX_PRESSURE, before + event.getBlockedDamage());
        s.getOrCreateTag().putFloat(PRESSURE, now);
        s.getOrCreateTag().putLong(HIT_AT, e.level().getGameTime());
        if (now >= MAX_PRESSURE && before < MAX_PRESSURE) {                            // lleno: silba la válvula
            e.level().playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.LAVA_EXTINGUISH, SoundSource.PLAYERS, 0.5F, 1.6F);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int timeLeft) {
        if (level instanceof ServerLevel server && user instanceof Player p && pressure(stack) >= MIN_PRESSURE) {
            shove(server, p, stack);
        }
    }

    private static void shove(ServerLevel level, Player p, ItemStack stack) {
        float pressure = pressure(stack), full = pressure / MAX_PRESSURE;
        stack.getOrCreateTag().putFloat(PRESSURE, 0);
        stack.getOrCreateTag().putLong(PUSH_AT, level.getGameTime());
        p.getCooldowns().addCooldown(stack.getItem(), COOLDOWN);
        Vec3 look = p.getLookAngle(), eye = p.getEyePosition();
        Vec3 flat = Vec3.directionFromRotation(0, p.getYRot());
        DamageSource source = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE), p);
        for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(RANGE), t -> canShove(p, t))) {
            Vec3 to = t.getBoundingBox().getCenter().subtract(p.getBoundingBox().getCenter());
            boolean touching = t.getBoundingBox().intersects(p.getBoundingBox().inflate(0.3));
            if (t.getBoundingBox().distanceToSqr(eye) > RANGE * RANGE || !touching && to.normalize().dot(look) < CONE && to.multiply(1, 0, 1).normalize().dot(flat) < CONE
                    || to.multiply(1, 0, 1).dot(flat) < 0 || !p.hasLineOfSight(t)) {
                continue;
            }
            t.invulnerableTime = 0;
            if (t.hurt(source, BASE_DAMAGE + pressure)) {
                t.knockback(0.8 + 1.4 * full, -flat.x, -flat.z);                      // los jefes lo resisten con su propio atributo
                t.hurtMarked = true;
            }
        }
        Vec3 c = eye.add(flat.scale(1.2)).add(0, -0.5, 0);
        level.sendParticles(ParticleTypes.CLOUD, c.x, c.y, c.z, 8 + (int) (16 * full), 0.35, 0.35, 0.35, 0.08 + 0.12 * full);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, c.x + flat.x, c.y, c.z + flat.z, 1, 0, 0, 0, 0);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 1.0F, 0.7F);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 0.6F + 0.6F * full, 0.7F);
    }

    private static boolean canShove(Player p, LivingEntity t) {
        if (t instanceof Player o) {
            return o != p && o.isAlive() && !o.isSpectator() && !o.getAbilities().invulnerable && !o.isAlliedTo(p) && !FriendlyFire.blocks(p, o);
        }
        return ExoMeleeEvents.foe(p, t);
    }

    /** Sin golpes ni guardia durante 5 s, la presión se escapa. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        if (level.isClientSide || level.getGameTime() % 10 != 0 || pressure(stack) <= 0
                || holder instanceof LivingEntity e && e.isUsingItem() && e.getUseItem() == stack
                || Math.abs(level.getGameTime() - stack.getOrCreateTag().getLong(HIT_AT)) < HOLD_TICKS) {
            return;
        }
        stack.getOrCreateTag().putFloat(PRESSURE, Math.max(0, pressure(stack) - 2));
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(ModItems.INERCITA_PLATE.get());
    }

    @Override
    public String getDescriptionId(ItemStack stack) {
        return getDescriptionId();                                                     // el escudo normal mira si lleva estandarte
    }

    /** La presión cambia el NBT: sin esto, el brazo bajaría y subiría con cada golpe. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack old, ItemStack now, boolean slotChanged) {
        return !old.is(now.getItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.tecnocinetico.hydraulic_shield.desc").withStyle(ChatFormatting.DARK_GRAY));
        if (pressure(stack) > 0) {
            tooltip.add(Component.translatable("item.tecnocinetico.hydraulic_shield.pressure", Math.round(pressure(stack)), MAX_PRESSURE).withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new com.bryanamaya.tecnocinetico.client.ShieldClientExtensions());
    }
}
