package com.bryanamaya.tecnocinetico.gear;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.item.weapon.LongGunItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Efectos de los módulos de clase del exoesqueleto ({@link ExoModuleItem}). Lógica en el servidor salvo el movimiento
 * propio del jugador (Garras de Escalada), que se calcula en los dos lados como el resto del movimiento. El estado de
 * cada habilidad está en el {@link TacticalGear} del jugador (sin estado estático compartido).
 * <ul>
 *   <li>Tirador: Brazos Estabilizadores (retroceso y apuntado: {@link ExoClass#recoilFactor} y el cliente), Computadora
 *       de Tiro (cliente), Recargador Automático (aquí), Recarga en carrera (cliente: sin él no se corre recargando).</li>
 *   <li>Combatiente: Placas de Blindaje, Embestida (tecla), Puños Hidráulicos, Adrenalina.</li>
 *   <li>Explorador: Garras de Escalada, Escáner de Terreno (tecla), Amortiguadores, Campo de Sigilo (tecla).</li>
 *   <li>Ingeniero: Servos de Fuerza ({@link ExoEvents}), Brazo Magnético, Dinamo Cinética, Soldador de Campo.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class ExoModuleEvents {

    public static final float PLATES = 0.20F;                 // daño menos de golpes, proyectiles y explosiones
    public static final int RAM_FE = 150, RAM_TICKS = 8, RAM_COOLDOWN = 120;
    public static final float RAM_DAMAGE = 6.0F;
    public static final int ADRENALINE_FE = 300, ADRENALINE_COOLDOWN = 1200;
    public static final int SCAN_FE = 200, SCAN_COOLDOWN = 300, SCAN_RADIUS = 12, SCAN_MAX = 160;
    public static final int STEALTH_MIN_FE = 100, STEALTH_FE_PER_HALF_SECOND = 8;
    public static final float ABSORB_FREE = 10.0F;            // bloques de caída sin daño
    public static final int DYNAMO_FE_PER_BLOCK = 3, DYNAMO_FE_PER_MINED = 4;
    public static final int WELD_FE = 15, WELD_EVERY = 40;

    private ExoModuleEvents() {}

    private static boolean has(Player p, TacticalGear g, java.util.function.Supplier<? extends net.minecraft.world.item.Item> m) {
        return g.hasModule(p, m.get());
    }

    // ------------------------------------------------------------------ tick del jugador

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Player p = event.player;
        TacticalGear g = TacticalGear.of(p).orElse(null);
        if (g == null || p.isSpectator()) {
            return;
        }
        // Garras de Escalada (los dos lados: el movimiento del jugador lo calcula su cliente)
        if (p.horizontalCollision && !p.onGround() && !p.isFallFlying() && has(p, g, ModItems.CLIMBING_CLAWS)) {
            Vec3 v = p.getDeltaMovement();
            p.setDeltaMovement(v.x, p.isShiftKeyDown() ? Math.max(v.y, 0) : Math.max(v.y, 0.2), v.z);
            p.fallDistance = 0;
        }
        if (p.level().isClientSide || !(p instanceof ServerPlayer sp)) {
            return;
        }
        if (p.tickCount % 20 == 0) {
            returnForeignModules(sp, g);
        }
        BioScan.tick(sp);
        if (p.tickCount % 40 == 0 && !p.getAbilities().instabuild) {                     // Bioescáner: gasta su batería
            for (int slot : new int[]{TacticalGear.WRIST, TacticalGear.WRIST_RIGHT}) {
                ItemStack s = g.active(p, slot);
                if (s.is(ModItems.BIO_SCANNER.get()) && GadgetItem.hasCharge(s)) {
                    GadgetItem.drain(s, 1);
                    g.setChanged();
                    break;
                }
            }
        }
        // Embestida en curso
        if (g.ramTicks > 0) {
            g.ramTicks--;
            for (Entity e : p.level().getEntities(p, p.getBoundingBox().inflate(0.8), e -> e instanceof LivingEntity && e.isAlive())) {
                if (g.ramHit.add(e.getId())) {
                    e.hurt(p.damageSources().playerAttack(p), RAM_DAMAGE);
                    Vec3 dir = e.position().subtract(p.position()).multiply(1, 0, 1).normalize();
                    ((LivingEntity) e).knockback(1.6, -dir.x, -dir.z);
                }
            }
        }
        // Campo de Sigilo: los enemigos que te tenían como objetivo te pierden; gasta mucha batería
        if (g.stealth && p.tickCount % 10 == 0) {
            if (!has(p, g, ModItems.STEALTH_FIELD) || !g.drain(STEALTH_FE_PER_HALF_SECOND)) {
                setStealth(sp, g, false);
            } else {
                for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32), m -> m.getTarget() == p)) {
                    m.setTarget(null);
                }
            }
        }
        // Recargador Automático: las armas de la barra que no están en la mano se cargan solas, despacio
        if (has(p, g, ModItems.AUTO_LOADER)) {
            for (int i = 0; i < 9; i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (i == p.getInventory().selected || !(s.getItem() instanceof LongGunItem gun)) {
                    g.autoLoad[i] = 0;
                    continue;
                }
                if (++g.autoLoad[i] >= gun.loadTicks(s) * 2) {
                    g.autoLoad[i] = 0;
                    if (gun.autoLoad(p, s)) {
                        ExoClass.use(p, ExoClass.USE_FE);
                    }
                }
            }
        }
        // Brazo Magnético: atrae los objetos tirados cerca
        if (p.tickCount % 4 == 0 && has(p, g, ModItems.MAGNETIC_ARM)) {
            Vec3 c = p.position().add(0, 0.6, 0);
            for (ItemEntity it : p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(7), e -> !e.hasPickUpDelay())) {
                Vec3 d = c.subtract(it.position());
                if (d.lengthSqr() > 1.0) {
                    it.setDeltaMovement(it.getDeltaMovement().scale(0.5).add(d.normalize().scale(0.35)));
                }
            }
        }
        // Dinamo Cinética: andar carga la batería
        double dx = p.getX() - g.lastX, dz = p.getZ() - g.lastZ;
        g.lastX = p.getX();
        g.lastZ = p.getZ();
        double step = Math.sqrt(dx * dx + dz * dz);
        if (step < 1.0 && p.onGround() && !p.isPassenger() && has(p, g, ModItems.KINETIC_DYNAMO)) {
            g.dynamoDist += step;
            if (g.dynamoDist >= 1.0) {
                g.charge((int) g.dynamoDist * DYNAMO_FE_PER_BLOCK);
                g.dynamoDist -= (int) g.dynamoDist;
            }
        }
        // Soldador de Campo: repara poco a poco armadura, herramientas y armas
        if (p.tickCount % WELD_EVERY == 0 && has(p, g, ModItems.FIELD_WELDER)) {
            weld(p, g);
        }
    }

    /** Módulos de clase que no son de la clase del marco puesto: vuelven al inventario. */
    private static void returnForeignModules(ServerPlayer p, TacticalGear g) {
        ExoClass cls = ExoFrameItem.classOf(g.get(TacticalGear.FRAME));
        if (cls == null) {
            return;                                                                  // sin marco: los puertos están cerrados
        }
        for (int port : TacticalGear.CLASS_PORTS) {
            ItemStack s = g.get(port);
            if (s.getItem() instanceof ExoModuleItem m && m.exoClass() != cls) {
                g.items().setStackInSlot(port, ItemStack.EMPTY);
                p.getInventory().placeItemBackInInventory(s);
            }
        }
    }

    private static void weld(Player p, TacticalGear g) {
        List<ItemStack> cands = new ArrayList<>();
        for (ItemStack s : p.getInventory().armor) {
            cands.add(s);
        }
        for (int i = 0; i < 9; i++) {
            cands.add(p.getInventory().getItem(i));
        }
        cands.add(p.getOffhandItem());
        for (ItemStack s : cands) {
            if (s.isDamageableItem() && s.isDamaged() && !(s.getItem() instanceof GadgetItem) && g.drain(WELD_FE)) {
                s.setDamageValue(s.getDamageValue() - 1);
                return;
            }
        }
    }

    // ------------------------------------------------------------------ daño

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        DamageSource src = event.getSource();
        // golpear o disparar a algo rompe el sigilo
        if (src.getEntity() instanceof ServerPlayer att && att != event.getEntity()) {
            TacticalGear.of(att).ifPresent(g -> {
                if (g.stealth) {
                    setStealth(att, g, false);
                }
            });
            // Puños Hidráulicos: los golpes críticos aturden y lanzan lejos
            if (src.is(DamageTypes.PLAYER_ATTACK) && src.getDirectEntity() == att && att.fallDistance > 0 && !att.onGround()
                    && !att.isInWater() && !att.onClimbable() && TacticalGear.hasModule(att, ModItems.HYDRAULIC_FISTS)) {
                LivingEntity t = event.getEntity();
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 4), att);
                t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 1), att);
                Vec3 dir = t.position().subtract(att.position()).multiply(1, 0, 1).normalize();
                t.knockback(1.4, -dir.x, -dir.z);
                ExoClass.use(att, 10);
            }
        }
        // Placas de Blindaje: menos daño de golpes, proyectiles y explosiones
        if (event.getEntity() instanceof Player victim && (src.getEntity() != null || src.is(DamageTypeTags.IS_EXPLOSION))
                && !src.is(DamageTypeTags.BYPASSES_ARMOR) && TacticalGear.hasModule(victim, ModItems.ARMOR_PLATES)) {
            event.setAmount(event.getAmount() * (1 - PLATES));
            ExoClass.use(victim, ExoClass.USE_FE);
        }
    }

    /** Adrenalina: al quedar con poca vida, fuerza y regeneración unos segundos (con tiempo de espera). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) {
            return;
        }
        float after = p.getHealth() - event.getAmount();
        if (after <= 0 || after > p.getMaxHealth() * 0.3F) {
            return;
        }
        TacticalGear g = TacticalGear.of(p).orElse(null);
        long now = p.level().getGameTime();
        if (g != null && now >= g.adrenalineReadyAt && g.hasModule(p, ModItems.ADRENALINE.get()) && g.drain(ADRENALINE_FE)) {
            g.adrenalineReadyAt = now + ADRENALINE_COOLDOWN;
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 120, 0));
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1));
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.0F, 1.2F);
            p.displayClientMessage(Component.translatable("message.tecnocinetico.exo_adrenaline").withStyle(ChatFormatting.GOLD), true);
        }
    }

    /** Amortiguadores: hasta 10 bloques de caída sin daño; lo demás, a la mitad. */
    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player p && TacticalGear.hasModule(p, ModItems.SHOCK_ABSORBERS)) {
            event.setDistance(Math.max(0, event.getDistance() - ABSORB_FREE));
            event.setDamageMultiplier(event.getDamageMultiplier() * 0.5F);
        }
    }

    /** Sigilo: los enemigos no pueden fijarte como objetivo. */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() instanceof Player p && !p.level().isClientSide
                && TacticalGear.of(p).map(g -> g.stealth).orElse(false)) {
            event.setCanceled(true);
        }
    }

    /** Dinamo Cinética: picar también carga. */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        Player p = event.getPlayer();
        if (!p.isCreative()) {
            TacticalGear.of(p).ifPresent(g -> {
                if (g.hasModule(p, ModItems.KINETIC_DYNAMO.get())) {
                    g.charge(DYNAMO_FE_PER_MINED);
                }
            });
        }
    }

    // ------------------------------------------------------------------ habilidades con tecla

    /** Tecla de habilidad de clase (servidor): Embestida (Combatiente) o Escáner de Terreno (Explorador). */
    public static void ability(ServerPlayer p) {
        TacticalGear g = TacticalGear.of(p).orElse(null);
        if (g == null || p.isSpectator()) {
            return;
        }
        long now = p.level().getGameTime();
        if (g.hasModule(p, ModItems.CHARGE_RAM.get())) {
            if (now < g.ramCooldownUntil || !g.drain(RAM_FE)) {
                p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.5F, 1.4F);
                return;
            }
            g.ramCooldownUntil = now + RAM_COOLDOWN;
            g.ramTicks = RAM_TICKS;
            g.ramHit.clear();
            Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
            p.setDeltaMovement(look.x * 1.7, 0.15, look.z * 1.7);
            p.hurtMarked = true;                                                     // manda el empujón al cliente
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 1.0F, 0.6F);
            return;
        }
        if (g.hasModule(p, ModItems.TERRAIN_SCANNER.get())) {
            if (now < g.scanCooldownUntil || !g.drain(SCAN_FE)) {
                p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.5F, 1.4F);
                return;
            }
            g.scanCooldownUntil = now + SCAN_COOLDOWN;
            scan(p);
        }
    }

    /** Busca menas y contenedores cerca y se los manda al cliente para marcarlos a través de las paredes. */
    private static void scan(ServerPlayer p) {
        List<BlockPos> ores = new ArrayList<>(), boxes = new ArrayList<>();
        BlockPos c = p.blockPosition();
        int r = SCAN_RADIUS;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = -r; x <= r && ores.size() < SCAN_MAX; x++) {
            for (int y = -r; y <= r && ores.size() < SCAN_MAX; y++) {
                for (int z = -r; z <= r && ores.size() < SCAN_MAX; z++) {
                    m.set(c.getX() + x, c.getY() + y, c.getZ() + z);
                    if (p.level().getBlockState(m).is(Tags.Blocks.ORES)) {
                        ores.add(m.immutable());
                    }
                }
            }
        }
        for (BlockEntity be : nearbyBlockEntities(p, r)) {
            if (be instanceof Container && boxes.size() < SCAN_MAX) {
                boxes.add(be.getBlockPos());
            }
        }
        com.bryanamaya.tecnocinetico.network.ModNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> p),
                new com.bryanamaya.tecnocinetico.network.ModNetwork.ScanResultPacket(ores, boxes));
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.6F, 1.8F);
    }

    private static List<BlockEntity> nearbyBlockEntities(ServerPlayer p, int r) {
        List<BlockEntity> out = new ArrayList<>();
        int cx0 = (p.getBlockX() - r) >> 4, cx1 = (p.getBlockX() + r) >> 4, cz0 = (p.getBlockZ() - r) >> 4, cz1 = (p.getBlockZ() + r) >> 4;
        AABB box = p.getBoundingBox().inflate(r);
        for (int cx = cx0; cx <= cx1; cx++) {
            for (int cz = cz0; cz <= cz1; cz++) {
                var chunk = p.level().getChunkSource().getChunkNow(cx, cz);
                if (chunk != null) {
                    for (BlockEntity be : chunk.getBlockEntities().values()) {
                        if (box.contains(be.getBlockPos().getCenter())) {
                            out.add(be);
                        }
                    }
                }
            }
        }
        return out;
    }

    /** Tecla de sigilo (servidor): enciende o apaga el Campo de Sigilo. */
    public static void toggleStealth(ServerPlayer p) {
        TacticalGear g = TacticalGear.of(p).orElse(null);
        if (g == null) {
            return;
        }
        if (g.stealth) {
            setStealth(p, g, false);
        } else if (g.hasModule(p, ModItems.STEALTH_FIELD.get()) && g.energy() >= STEALTH_MIN_FE) {
            setStealth(p, g, true);
            for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32), m -> m.getTarget() == p)) {
                m.setTarget(null);
            }
        }
    }

    private static void setStealth(ServerPlayer p, TacticalGear g, boolean on) {
        if (g.stealth == on) {
            return;
        }
        g.stealth = on;
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), on ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE,
                SoundSource.PLAYERS, 0.5F, on ? 1.6F : 1.2F);
        p.displayClientMessage(Component.translatable(on ? "message.tecnocinetico.exo_stealth_on" : "message.tecnocinetico.exo_stealth_off")
                .withStyle(on ? ChatFormatting.GREEN : ChatFormatting.GRAY), true);
        com.bryanamaya.tecnocinetico.network.ModNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> p),
                new com.bryanamaya.tecnocinetico.network.ModNetwork.StealthStatePacket(on));
    }
}
