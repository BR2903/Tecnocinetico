package com.bryanamaya.tecnocinetico.item.weapon;

import com.bryanamaya.tecnocinetico.item.custom.AmmoPackItem;
import com.bryanamaya.tecnocinetico.item.custom.MagazineItem;

import com.bryanamaya.tecnocinetico.gear.TacticalGear;
import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;
import com.bryanamaya.tecnocinetico.particle.ModParticles;
import com.bryanamaya.tecnocinetico.rules.WaterBallistics;
import com.bryanamaya.tecnocinetico.sound.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Supplier;

/**
 * Arma larga (Escopeta de caño, Rifle de cerrojo; tier 2: Escopeta de corredera, Rifle semiautomático, Subfusil).
 * Comparte con la pistola la entrada (clic izquierdo dispara, derecho apunta, R recarga) y el estado de animación
 * del cliente. El {@link Action mecanismo} decide cómo recarga y qué suena tras cada disparo:
 * - BREAK / BOLT / PUMP: cartucho a cartucho (disparar durante la recarga la interrumpe);
 * - SEMI / AUTO: cargador entero (al terminar el tiempo de recarga mete todo lo que quepa); AUTO dispara mientras
 *   se mantiene el clic y su dispersión crece con la ráfaga ("Heat").
 *
 * NBT: "Ammo" (cargados), "Loading" (recargando), "LoadTimer" (ticks hasta el siguiente cartucho/fin),
 * "Heat" (ráfaga del automático), "LastShot" (tick del último disparo del automático).
 * La munición sale de las ranuras de munición del Equipo Táctico y del inventario.
 */
public class LongGunItem extends Item {

    /** Estadísticas del arma (todo lo que cambia entre escopeta y rifle). */
    public record Stats(int capacity, Supplier<Item> ammo, int pellets, float damage, double range, float spreadDeg,
                        float aimSpreadDeg, int shotCooldown, int loadTicks, float pitchKick, float yawKick, float aimZoom,
                        float firePitch) {}

    /** Mecanismo: cómo se recarga y se acciona. */
    public enum Action {
        /** Basculante, cerrojo, corredera, tambor (cartucho a cartucho); semiautomática, automática, de carga (cargador). */
        BREAK, BOLT, PUMP, DRUM, SEMI, AUTO, CHARGE;

        public boolean boxReload() {
            return this == SEMI || this == AUTO || this == CHARGE;
        }
    }

    /** Duración de este paso de recarga (con el bono del exoesqueleto), para la animación. */
    private static final String TAG_TOTAL = "LoadTotal";
    private static final String TAG_AMMO = "Ammo", TAG_LOADING = "Loading", TAG_TIMER = "LoadTimer", TAG_HEAT = "Heat",
            TAG_LAST = "LastShot", TAG_CYCLE = "CycleSoundAt";

    private final Stats stats;
    private final WeaponModule.Family family;
    private final Action action;

    public LongGunItem(WeaponModule.Family family, Stats stats, Properties properties) {
        this(family, stats.capacity() == 2 ? Action.BREAK : Action.BOLT, stats, properties);
    }

    public LongGunItem(WeaponModule.Family family, Action action, Stats stats, Properties properties) {
        super(properties.stacksTo(1).setNoRepair().durability(switch (action) {
            case BREAK -> 500;
            case BOLT -> 700;
            case PUMP -> 900;
            case DRUM -> 600;
            case SEMI -> 1000;
            case AUTO -> 1600;
            case CHARGE -> 400;
        }));
        this.stats = stats;
        this.family = family;
        this.action = action;
    }

    public Action action() {
        return action;
    }

    public Stats stats() {
        return stats;
    }

    public WeaponModule.Family family() {
        return family;
    }

    // ------------------------------------------------------------------ estadísticas con los módulos instalados

    private static boolean has(ItemStack s, WeaponModule m) {
        return WeaponModule.has(s, m);
    }

    public float spread(ItemStack s, boolean aiming) {
        float base = aiming ? stats.aimSpreadDeg() : stats.spreadDeg();
        if (action == Action.AUTO && s.getTag() != null) {
            float growth = has(s, WeaponModule.FOREGRIP) || has(s, WeaponModule.HEAVY_BARREL) || has(s, WeaponModule.COOLING_JACKET) ? 0.06F : 0.12F;
            base *= 1.0F + growth * s.getTag().getFloat(TAG_HEAT);         // la ráfaga abre el grupo
        }
        if (aiming && has(s, WeaponModule.HOLO_SIGHT)) {
            base *= 0.5F;
        }
        if (has(s, WeaponModule.CHOKE)) {
            base *= 0.6F;
        }
        if (has(s, WeaponModule.SAWED_OFF)) {
            base *= 1.5F;
        }
        return base;
    }

    public float damage(ItemStack s) {
        return stats.damage() * (has(s, WeaponModule.SAWED_OFF) ? 1.25F : 1.0F) * (has(s, WeaponModule.HEAVY_BARREL) ? 1.25F : 1.0F)
                * (has(s, WeaponModule.OVERCHARGE_COIL) ? 1.25F : 1.0F) * (has(s, WeaponModule.DISCHARGE_CAPACITOR) ? 1.3F : 1.0F)
                + (has(s, WeaponModule.RIFLE_BARREL) ? 6.0F : 0.0F);
    }

    public double range(ItemStack s) {
        return stats.range() * (has(s, WeaponModule.SAWED_OFF) ? 0.7D : 1.0D) * (has(s, WeaponModule.SUPPRESSOR) ? 0.85D : 1.0D) * (has(s, WeaponModule.FOCUS_LENS) ? 1.5D : 1.0D)
                + (has(s, WeaponModule.RIFLE_BARREL) ? 20.0D : 0.0D);
    }

    public int loadTicks(ItemStack s) {
        float f = (has(s, WeaponModule.SPEED_LOADER) ? 0.6F : 1.0F) * (has(s, WeaponModule.DRUM_MAG) ? 1.4F : 1.0F)
                * (has(s, WeaponModule.BELT_BOX) ? 1.3F : 1.0F) * (has(s, WeaponModule.DUAL_MAG) ? 1.3F : 1.0F)
                * (has(s, WeaponModule.QUICK_DRUM) || has(s, WeaponModule.ROCKET_LOADER) ? 0.6F : 1.0F);
        return Math.max(4, Math.round(stats.loadTicks() * f));
    }

    public int cooldown(ItemStack s) {
        // mínimo 4 ticks entre disparos salvo en las automáticas (antes el mínimo frenaba también al subfusil)
        return Math.max(action == Action.AUTO ? 1 : 4, Math.round(stats.shotCooldown()
                * (has(s, WeaponModule.POLISHED_BOLT) ? 0.65F : 1.0F) * (has(s, WeaponModule.FAST_BOLT) ? 0.7F : 1.0F)));
    }

    /** Balas que caben (el Cargador de Tambor y la Caja de Cinta Larga lo suben). */
    public int capacity(ItemStack s) {
        return has(s, WeaponModule.DRUM_MAG) ? 35 : has(s, WeaponModule.BELT_BOX) ? 100 : has(s, WeaponModule.DUAL_MAG) ? 50
                : has(s, WeaponModule.BIG_DRUM) ? 6 : has(s, WeaponModule.TWIN_TUBE) ? 2 : has(s, WeaponModule.CELL_REGULATOR) ? 9
                : has(s, WeaponModule.BIG_AMMO_BOX) ? 300 : stats.capacity();
    }

    /** Multiplicador del retroceso (lo aplica el cliente): empuñadura, freno de boca y bípode agachado. */
    public float recoilFactor(ItemStack s, Player player) {
        float f = 1.0F;
        if (has(s, WeaponModule.FOREGRIP)) {
            f *= 0.6F;
        }
        if (has(s, WeaponModule.COMPENSATOR)) {
            f *= 0.6F;
        }
        if (has(s, WeaponModule.MUZZLE_BRAKE)) {
            f *= 0.5F;
        }
        if (has(s, WeaponModule.BIPOD) && player.isCrouching()) {
            f *= 0.3F;
        }
        return f;
    }

    /** Silenciador: disparo apagado y sin fogonazo. */
    public static boolean suppressed(ItemStack s) {
        return has(s, WeaponModule.SUPPRESSOR);
    }

    /** Enemigos extra que atraviesa cada bala (Cañón Perforante). */
    public int pierceCount(ItemStack s) {
        return has(s, WeaponModule.PIERCING_BARREL) ? 2 : 0;
    }

    /**
     * Al quitar un módulo de capacidad, las balas que ya no caben salen en un cargador del arma (no se pierden).
     * Devuelve ese cargador o vacío.
     */
    public ItemStack ejectOverflow(ItemStack gun) {
        int extra = getAmmo(gun) - capacity(gun);
        if (extra <= 0) {
            return ItemStack.EMPTY;
        }
        setAmmo(gun, capacity(gun));
        if (!GunMagazines.magazineFed(this)) {
            // granadas y cohetes (1 por objeto): vuelven al inventario del mismo tipo que estaban cargados
            Item ammo = stats.ammo().get();
            if (com.bryanamaya.tecnocinetico.item.custom.AmmoPackItem.size(ammo) != 1 || this instanceof PulseCannonItem) {
                return ItemStack.EMPTY;                                       // (las células de impulso no se parten)
            }
            Item kind = com.bryanamaya.tecnocinetico.item.custom.KineticRounds.isSeeker(gun) ? com.bryanamaya.tecnocinetico.item.custom.KineticRounds.seekerOf(ammo)
                    : com.bryanamaya.tecnocinetico.item.custom.KineticRounds.is(gun) ? com.bryanamaya.tecnocinetico.item.custom.KineticRounds.kineticOf(ammo) : ammo;
            return new ItemStack(kind != null ? kind : ammo, extra);
        }
        ItemStack mag = new ItemStack(GunMagazines.of(this).get(0));
        MagazineItem.setContents(mag, extra, 0);
        com.bryanamaya.tecnocinetico.item.custom.KineticRounds.set(mag, com.bryanamaya.tecnocinetico.item.custom.KineticRounds.is(gun));
        return mag;
    }

    public float zoom(ItemStack s) {
        if (integratedScope()) {
            return 0.15F;
        }
        return has(s, WeaponModule.SCOPE) ? 0.22F : stats.aimZoom();
    }

    /** Mira telescópica integrada (francotirador): visor al apuntar sin necesitar el módulo. */
    protected boolean integratedScope() {
        return false;
    }

    public static boolean hasScope(ItemStack s) {
        return has(s, WeaponModule.SCOPE) || (s.getItem() instanceof LongGunItem g && g.integratedScope());
    }

    // ------------------------------------------------------------------ estado

    public static int getAmmo(ItemStack s) {
        return s.getTag() == null ? 0 : s.getTag().getInt(TAG_AMMO);
    }

    protected static void setAmmo(ItemStack s, int n) {
        s.getOrCreateTag().putInt(TAG_AMMO, Math.max(0, n));
    }

    public static boolean isLoading(ItemStack s) {
        return s.getTag() != null && s.getTag().getBoolean(TAG_LOADING);
    }

    /** Progreso de meter el cartucho actual (0..1) mientras recarga; 0 si no recarga. Lo usa la animación. */
    public static float loadProgress(ItemStack s, float partialTick) {
        if (!isLoading(s) || !(s.getItem() instanceof LongGunItem g)) {
            return 0.0F;
        }
        float left = s.getTag().getInt(TAG_TIMER) - partialTick;
        int total = s.getTag().contains(TAG_TOTAL) ? Math.max(1, s.getTag().getInt(TAG_TOTAL)) : g.loadTicks(s);
        return Mth.clamp(1.0F - left / total, 0.0F, 1.0F);
    }

    /** Pone el temporizador de recarga con el bono del Tirador y guarda la duración para la animación. */
    private static void setTimer(CompoundTag tag, Player player, int ticks) {
        int t = Math.max(2, Math.round(ticks * com.bryanamaya.tecnocinetico.gear.ExoClass.reloadFactor(player)));
        tag.putInt(TAG_TIMER, t);
        tag.putInt(TAG_TOTAL, t);
    }

    /**
     * Recargador Automático (módulo del Tirador): mete munición en un arma que NO está en la mano, como si terminara un
     * paso de recarga. Devuelve true si cargó algo. Solo servidor.
     */
    public boolean autoLoad(Player player, ItemStack gun) {
        if (isLoading(gun) || getAmmo(gun) >= capacity(gun) || player.getAbilities().instabuild) {
            return false;
        }
        if (action.boxReload()) {
            if (!canReloadNow(gun) || count(player) == 0) {
                return false;
            }
            int add = boxRefill(player, gun);
            if (add <= 0) {
                return false;
            }
            setAmmo(gun, getAmmo(gun) + add);
            return true;
        }
        if (count(player) > 0 && take(player)) {
            setAmmo(gun, getAmmo(gun) + 1);
            return true;
        }
        return false;
    }

    /** Ticks de recarga: cartucho a cartucho, o el cargador entero (más lento) en SEMI/AUTO. */
    private int reloadStep(ItemStack s) {
        return loadTicks(s);
    }

    public boolean canFireNow(Player player, ItemStack s) {
        return WeaponTiers.canUse(player, this) && !player.getCooldowns().isOnCooldown(this) && (player.getAbilities().instabuild || getAmmo(s) > 0);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return InteractionResultHolder.fail(player.getItemInHand(hand));     // clic derecho = apuntar (cliente)
    }

    @Override
    public boolean canAttackBlock(net.minecraft.world.level.block.state.BlockState state, Level level,
                                  net.minecraft.core.BlockPos pos, Player player) {
        return false;
    }

    // ------------------------------------------------------------------ disparo (servidor)

    public void tryFire(ServerPlayer player, boolean aiming) {
        tryFire(player, aiming, 1.0F);
    }

    /** Disparo; {@code charge} (0..1) solo lo usan las armas de carga (Rifle de Riel). */
    public void tryFire(ServerPlayer player, boolean aiming, float charge) {
        ItemStack gun = player.getMainHandItem();
        if (gun.getItem() != this) {
            return;
        }
        if (!WeaponTiers.canUse(player, this)) {
            player.displayClientMessage(WeaponTiers.needs(WeaponTiers.required(this)).copy().withStyle(net.minecraft.ChatFormatting.RED), true);
            return;
        }
        long now = player.level().getGameTime();
        if (action == Action.AUTO) {
            // un tick de margen por el lag, pero nunca dos disparos en el mismo tick (minigun: cadencia 1)
            if (now - gun.getOrCreateTag().getLong(TAG_LAST) < Math.max(1, cooldown(gun) - 1)) {
                return;
            }
        } else if (player.getCooldowns().isOnCooldown(this)) {
            return;
        }
        if (!readyToFire(player, gun)) {
            return;                                                           // p. ej. la minigun aún gira
        }
        if (!player.getAbilities().instabuild && WeaponWear.blockIfJammed(gun, player)) {
            return;                                                           // gastada: al yunque
        }
        boolean creative = player.getAbilities().instabuild;
        if (isLoading(gun)) {
            // Interrumpir no debe reproducir un cierre justo antes del estampido.
            gun.getOrCreateTag().putBoolean(TAG_LOADING, false);
            gun.getOrCreateTag().remove(TAG_TIMER);
        }
        if (!creative && getAmmo(gun) <= 0) {
            startReload(player, gun);
            return;
        }
        Level level = player.level();
        if (action == Action.AUTO) {
            CompoundTag tag = gun.getOrCreateTag();
            tag.putLong(TAG_LAST, now);
            tag.putFloat(TAG_HEAT, Math.min(8.0F, tag.getFloat(TAG_HEAT) + 1.0F));
        }
        shoot(level, player, gun, aiming, charge);
        if (!creative) {
            if (!com.bryanamaya.tecnocinetico.gear.ExoShooterEvents.freeShot(player, this)) {
                setAmmo(gun, getAmmo(gun) - 1);
            }
            WeaponWear.wear(gun, player);                                      // nunca se rompe (perdería módulos y balas)
        }
        SoundEvent fire = fireSound();
        if (fire != null) {
            float pitch = fire == ModSounds.PISTOL_FIRE.get() ? stats.firePitch() : firePitchFor();
            boolean quiet = suppressed(gun);                                  // silenciador: se oye a pocos bloques
            level.playSound(null, player.getX(), player.getY(), player.getZ(), fire, SoundSource.PLAYERS,
                    (action == Action.AUTO ? 1.0F : 1.4F) * (quiet ? 0.25F : 1.0F),
                    pitch * (quiet ? 1.35F : 1.0F) + level.random.nextFloat() * 0.06F);
        }
        if (action != Action.AUTO) {
            player.getCooldowns().addCooldown(this, com.bryanamaya.tecnocinetico.gear.ExoShooterEvents.cooldown(player, cooldown(gun)));
        }
        if (action == Action.BOLT || action == Action.PUMP) {
            // Primero dispara; el mecanismo se acciona después, sin insertar munición.
            int delay = Math.max(3, Math.min(action == Action.PUMP ? 6 : 10, cooldown(gun) / 2));
            gun.getOrCreateTag().putLong(TAG_CYCLE, now + delay);
        }
    }

    /** Sonido de disparo de esta arma (null = sin disparo audible, p. ej. el lanzallamas que ruge por su cuenta). */
    @org.jetbrains.annotations.Nullable
    protected SoundEvent fireSound() {
        String id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(this).getPath();
        return switch (id) {
            case "revolver" -> ModSounds.REVOLVER_FIRE.get();
            case "pipe_shotgun", "pump_shotgun" -> ModSounds.SHOTGUN_FIRE.get();
            case "bolt_rifle" -> ModSounds.RIFLE_FIRE.get();
            case "kinetic_sniper" -> ModSounds.SNIPER_FIRE.get();
            case "semi_rifle" -> ModSounds.SEMI_FIRE.get();
            case "kinetic_smg" -> ModSounds.SMG_FIRE.get();
            case "assault_rifle", "light_machine_gun" -> ModSounds.AUTO_FIRE.get();
            case "minigun" -> ModSounds.MINIGUN_FIRE.get();
            case "rail_rifle" -> ModSounds.RAIL_FIRE.get();
            case "pulse_cannon" -> ModSounds.PULSE_FIRE.get();
            case "void_emitter" -> ModSounds.VOID_EMIT.get();
            case "singularity_rifle" -> ModSounds.SINGULARITY_FIRE.get();
            case "antimatter_rifle" -> ModSounds.ANTIMATTER_FIRE.get();
            case "gravity_shotgun" -> ModSounds.GRAVITY_FIRE.get();
            case "arc_caster" -> ModSounds.ARC_FIRE.get();
            case "grenade_launcher" -> ModSounds.GRENADE_LAUNCH.get();
            case "rocket_launcher" -> ModSounds.ROCKET_LAUNCH.get();
            case "flamethrower", "heavy_launcher" -> null;                       // el Lanzamisiles Pesado suena al salir el misil
            default -> ModSounds.PISTOL_FIRE.get();
        };
    }

    /** Tono del sonido propio: la escopeta de caño suena algo más grave y sucia, la ametralladora más grave que el fusil. */
    private float firePitchFor() {
        String id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(this).getPath();
        return switch (id) {
            case "pipe_shotgun" -> 0.88F;
            case "light_machine_gun" -> 0.86F;
            default -> 0.97F;
        };
    }

    // ------------------------------------------------------------------ armas de carga (Action.CHARGE)

    /** Ticks que hay que mantener el clic para la carga completa. */
    public int fullCharge(ItemStack gun) {
        return 30;
    }

    /** Carga mínima (0..1) con la que dispara al soltar. */
    public float minCharge() {
        return 0.3F;
    }

    /** Servidor: el jugador empieza a cargar. */
    public void chargeStarted(ServerPlayer player, ItemStack gun) {}

    /** Servidor: soltó antes de la carga mínima o dejó de cargar. */
    public void chargeCancelled(ServerPlayer player) {}

    /** Cliente: texto propio mientras carga (null = la barra de siempre). */
    @Nullable
    public Component chargeText(Player player, ItemStack gun, float charge) {
        return null;
    }

    /** ¿Puede disparar ya? (la minigun necesita girar antes). Se llama en cada intento de disparo. */
    protected boolean readyToFire(ServerPlayer player, ItemStack gun) {
        return true;
    }

    /** El disparo en sí (rayos con perdigones). Las armas tier 3 lo cambian (riel, granadas, onda). */
    protected void shoot(Level level, ServerPlayer player, ItemStack gun, boolean aiming, float charge) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        float spread = spread(gun, aiming) * (has(gun, WeaponModule.BIPOD) && player.isCrouching() ? 0.35F : 1.0F)
                * com.bryanamaya.tecnocinetico.gear.ExoClass.spreadFactor(player) * com.bryanamaya.tecnocinetico.gear.ExoShooterEvents.spread(player, action == Action.AUTO);
        for (int i = 0; i < stats.pellets(); i++) {
            Vec3 dir = spread(look, spread, player.getRandom());
            firePellet(level, player, gun, eye, dir, aiming, i == 0);
        }
    }

    protected static Vec3 spread(Vec3 look, float deg, net.minecraft.util.RandomSource r) {
        if (deg <= 0) {
            return look;
        }
        double rad = Math.toRadians(deg);
        Vec3 up = Math.abs(look.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = look.cross(up).normalize();
        Vec3 up2 = right.cross(look).normalize();
        double a = r.nextDouble() * Math.PI * 2, m = Math.sqrt(r.nextDouble()) * Math.tan(rad);
        return look.add(right.scale(Math.cos(a) * m)).add(up2.scale(Math.sin(a) * m)).normalize();
    }

    protected void firePellet(Level level, Player player, ItemStack gun, Vec3 eye, Vec3 dir, boolean aiming, boolean flash) {
        Vec3 end = eye.add(dir.scale(range(gun)));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) {
            end = block.getLocation();
        }
        WaterBallistics.Loss loss = waterLoss(gun);
        Vec3 wet = WaterBallistics.stop(level, eye, end, loss);                // el agua frena la bala
        boolean drowned = wet != end;
        end = wet;
        Vec3 rayEnd = end;
        // Con Cañón Perforante la bala sigue tras el primer enemigo (hasta pierceCount más, cada uno -25 % de daño)
        int pierce = pierceCount(gun);
        java.util.List<Entity> done = new java.util.ArrayList<>();
        Vec3 from = eye;
        float dmg = damage(gun);
        EntityHitResult hit = null;
        for (int n = 0; n <= pierce; n++) {
            AABB search = player.getBoundingBox().expandTowards(rayEnd.subtract(eye)).inflate(1.0D);
            EntityHitResult h = ProjectileUtil.getEntityHitResult(level, player, from, rayEnd, search,
                    e -> !e.isSpectator() && e.isPickable() && !player.isPassengerOfSameVehicle(e) && !e.hasPassenger(player)
                            && !done.contains(e), 0.0F);
            if (h == null) {
                break;
            }
            hit = h;
            Entity t = h.getEntity();
            done.add(t);
            Vec3 at = t.getBoundingBox().clip(from, rayEnd).orElse(t.getBoundingBox().getCenter());
            if (n == 0 || pierce == 0) {
                end = at;
            }
            from = at;
            t.invulnerableTime = 0;
            float left = dmg * WaterBallistics.factor(level, eye, at, loss);
            boolean hurt = t.hurt(WeaponDamage.bullet(level, player), kineticCapable()
                    ? com.bryanamaya.tecnocinetico.item.custom.KineticRounds.bulletDamage(t, left, com.bryanamaya.tecnocinetico.item.custom.KineticRounds.is(gun)) : left);
            if (hurt && kineticCapable() && com.bryanamaya.tecnocinetico.item.custom.KineticRounds.is(gun) && level instanceof ServerLevel server) {
                com.bryanamaya.tecnocinetico.item.custom.KineticRounds.onHit(server, player, t, left, dir);   // impacto cinético
            }
            if (flash && n == 0) {
                player.playNotifySound(ModSounds.PISTOL_HIT.get(), SoundSource.PLAYERS, 0.5F, 1.0F);
            }
            dmg *= 0.75F;
        }
        if (pierce > 0 && hit != null) {
            end = rayEnd;                                                    // la traza atraviesa hasta el final
        }
        if (level instanceof ServerLevel server) {
            effects(server, player, dir, end, !drowned && (hit == null || pierce > 0) ? block : null, aiming, flash);
        }
    }

    /** Cuánta agua aguantan las balas de esta arma: los perdigones muy poca; las cinéticas, el doble. */
    protected WaterBallistics.Loss waterLoss(ItemStack gun) {
        WaterBallistics.Loss loss = stats.pellets() > 1 ? WaterBallistics.SHOTGUN : WaterBallistics.BULLET;
        return kineticCapable() && com.bryanamaya.tecnocinetico.item.custom.KineticRounds.is(gun) ? loss.times(WaterBallistics.KINETIC) : loss;
    }

    protected static void effects(ServerLevel server, Player player, Vec3 dir, Vec3 end, @Nullable BlockHitResult block,
                                boolean aiming, boolean flash) {
        ItemStack gun = player.getMainHandItem();
        boolean rail = gun.getItem() instanceof RailRifleItem;
        boolean kinetic = gun.getItem() instanceof LongGunItem lg && lg.kineticCapable()
                && com.bryanamaya.tecnocinetico.item.custom.KineticRounds.is(gun);
        if (player instanceof ServerPlayer sp) {
            flash = flash && !suppressed(gun)                                  // silenciador: sin fogonazo
                    && !WaterBallistics.inWater(server, player.getEyePosition());   // ni humo bajo el agua
            WeaponEffects.send(sp, gun, aiming, rail ? com.bryanamaya.tecnocinetico.network.WeaponEffectPacket.ARC
                    : kinetic ? com.bryanamaya.tecnocinetico.network.WeaponEffectPacket.KINETIC
                    : com.bryanamaya.tecnocinetico.network.WeaponEffectPacket.TRACER, end, flash);
        }
        WaterBallistics.bubbles(server, player.getEyePosition().add(dir.scale(1.2)), end);
        if (block == null && WaterBallistics.inWater(server, end)) {
            return;                                                            // se queda en el agua (o da a alguien dentro): sin chispas
        }
        // energía cian solo con cinetrita (riel o bala cinética); la bala corriente salta chispas de metal
        server.sendParticles(rail || kinetic ? ModParticles.KINETIC_SPARK.get() : ModParticles.BULLET_SPARK.get(),
                end.x, end.y, end.z, 4, 0.04, 0.04, 0.04, 0.15);
        if (block != null && block.getType() == HitResult.Type.BLOCK) {
            BlockState st = server.getBlockState(block.getBlockPos());
            if (!st.isAir()) {
                server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, st), end.x, end.y, end.z, 5, 0.06, 0.06, 0.06, 0.1);
            }
        }
    }

    // ------------------------------------------------------------------ recarga cartucho a cartucho

    public void startReload(Player player, ItemStack gun) {
        if (isLoading(gun) || getAmmo(gun) >= capacity(gun) || !player.getAbilities().instabuild && !canReloadNow(gun)) {
            return;
        }
        if (seekerAmmo() != null && getAmmo(gun) == 0) {                     // Mayús+R: munición perseguidora
            gun.getOrCreateTag().putBoolean(TAG_LOAD_SEEKER, player.isShiftKeyDown());
        }
        if (!player.getAbilities().instabuild && count(player) == 0) {
            Item need = GunMagazines.magazineFed(this) ? GunMagazines.of(this).get(0) : loadSeeker(gun) ? seekerAmmo() : stats.ammo().get();
            player.displayClientMessage(Component.translatable(GunMagazines.magazineFed(this) ? "message.tecnocinetico.no_magazine_for"
                    : "message.tecnocinetico.no_ammo_for", need.getDescription()).withStyle(ChatFormatting.RED), true);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.PISTOL_DRY_FIRE.get(),
                    SoundSource.PLAYERS, 0.8F, 0.9F);
            return;
        }
        CompoundTag tag = gun.getOrCreateTag();
        tag.remove(TAG_CYCLE);
        tag.putBoolean(TAG_LOADING, true);
        setTimer(tag, player, reloadStep(gun));
        com.bryanamaya.tecnocinetico.gear.ExoClass.use(player, com.bryanamaya.tecnocinetico.gear.ExoClass.USE_FE);
        float pitch = switch (action) {                                       // abrir la escopeta / el cerrojo / sacar el cargador
            case BREAK -> 0.75F;
            case PUMP -> 0.9F;
            case SEMI, AUTO -> 1.0F;
            default -> 1.1F;
        };
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.PISTOL_MAG_OUT.get(),
                SoundSource.PLAYERS, 0.7F, pitch);
    }

    /** Las armas con célula o depósito solo recargan cuando su boxRefill aceptaría (si no, animación para nada). */
    protected boolean canReloadNow(ItemStack gun) {
        return true;
    }

    private void stopLoading(Player player, ItemStack gun) {
        gun.getOrCreateTag().putBoolean(TAG_LOADING, false);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.PISTOL_SLIDE.get(),
                SoundSource.PLAYERS, 0.8F, action == Action.BREAK ? 0.7F : action == Action.PUMP ? 0.6F : 1.0F);    // cerrar
    }

    @Override
    public void inventoryTick(ItemStack gun, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player player)) {
            return;
        }
        CompoundTag pending = gun.getTag();
        if (pending != null && pending.contains(TAG_CYCLE)) {
            long due = pending.getLong(TAG_CYCLE);
            if (!selected || player.getMainHandItem() != gun || !player.isAlive() || isLoading(gun)) {
                pending.remove(TAG_CYCLE);
            } else if (level.getGameTime() >= due) {
                pending.remove(TAG_CYCLE);
                if (level.getGameTime() - due <= 2) { // No reproducir ciclos antiguos al cargar un mundo.
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            action == Action.PUMP ? ModSounds.SHOTGUN_PUMP.get() : ModSounds.RIFLE_BOLT.get(),
                            SoundSource.PLAYERS, .65F, 1.0F);
                }
            }
        }
        if (action == Action.AUTO && gun.getTag() != null && gun.getTag().getFloat(TAG_HEAT) > 0
                && level.getGameTime() - gun.getTag().getLong(TAG_LAST) > 3) {
            gun.getTag().putFloat(TAG_HEAT, Math.max(0.0F, gun.getTag().getFloat(TAG_HEAT) - 0.5F));   // se enfría
        }
        if (!isLoading(gun)) {
            return;
        }
        if (!selected || player.getMainHandItem() != gun) {                   // (en la otra mano "selected" puede ser true)
            stopLoading(player, gun);                                         // cambiar de objeto cancela
            return;
        }
        CompoundTag tag = gun.getTag();
        int t = tag.getInt(TAG_TIMER) - 1;
        if (t > 0) {
            tag.putInt(TAG_TIMER, t);
            return;
        }
        if (action.boxReload() || GunMagazines.magazineFed(this)) {          // cargador entero
            setAmmo(gun, getAmmo(gun) + boxRefill(player, gun));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.PISTOL_MAG_IN.get(),
                    SoundSource.PLAYERS, 0.8F, 1.0F);
            stopLoading(player, gun);
            return;
        }
        if (player.getAbilities().instabuild || take(player)) {
            setAmmo(gun, getAmmo(gun) + 1);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.PISTOL_MAG_IN.get(),
                    SoundSource.PLAYERS, 0.6F, 1.4F);                         // cartucho dentro
        }
        if (getAmmo(gun) >= capacity(gun) || (!player.getAbilities().instabuild && count(player) == 0)) {
            stopLoading(player, gun);
        } else {
            setTimer(tag, player, loadTicks(gun));
        }
    }

    /**
     * Recarga de cargador entero: cuántos disparos añade. Con cargador ({@link GunMagazines}), saca las balas del
     * cargador compatible más lleno (lo que no cabe se queda en él); si no, de los paquetes de munición.
     */
    protected int boxRefill(Player player, ItemStack gun) {
        int want = capacity(gun) - getAmmo(gun);
        if (GunMagazines.magazineFed(this)) {
            if (player.getAbilities().instabuild) {
                return want;
            }
            // con tambor o caja larga caben más balas que en un cargador: se vacían varios (como mucho 3)
            int got = 0;
            for (int i = 0; i < 3 && got < want; i++) {
                int n = takeFromMagazine(player, want - got, gun);
                if (n <= 0) {
                    break;
                }
                got += n;
                setAmmo(gun, getAmmo(gun) + n);                               // (así el siguiente cargador ve el tipo cargado)
            }
            setAmmo(gun, getAmmo(gun) - got);
            return got;
        }
        if (kineticCapable()) {
            boolean kinetic = getAmmo(gun) > 0 ? com.bryanamaya.tecnocinetico.item.custom.KineticRounds.is(gun) : com.bryanamaya.tecnocinetico.item.custom.KineticRounds.chooseFor(player, stats.ammo().get());
            com.bryanamaya.tecnocinetico.item.custom.KineticRounds.set(gun, kinetic);
            return player.getAbilities().instabuild ? want : AmmoPackItem.take(player, com.bryanamaya.tecnocinetico.item.custom.KineticRounds.pack(stats.ammo().get(), kinetic), want);
        }
        return AmmoPackItem.take(player, stats.ammo().get(), want);
    }

    private static final String TAG_LOAD_SEEKER = "LoadSeeker", TAG_SEEKER_LOADED = "SeekerLoaded";

    /**
     * Munición perseguidora que carga directamente (lanzacohetes: Cohete Perseguidor, con Mayús+R), o null.
     * El francotirador la recibe de un peine con Balas de Rifle Perseguidoras ({@link #seeksFromMagazine()}).
     */
    @Nullable
    protected Item seekerAmmo() {
        return null;
    }

    /** ¿Las balas perseguidoras de sus cargadores persiguen? (francotirador). En otras armas vuelan rectas. */
    protected boolean seeksFromMagazine() {
        return false;
    }

    private static boolean loadSeeker(ItemStack gun) {
        return gun.getTag() != null && gun.getTag().getBoolean(TAG_LOAD_SEEKER);
    }

    /** Balas perseguidoras cargadas (van arriba: se disparan primero). */
    public static int seekerLoaded(ItemStack gun) {
        return gun.getTag() == null ? 0 : Math.min(gun.getTag().getInt(TAG_SEEKER_LOADED), getAmmo(gun));
    }

    protected static void setSeekerLoaded(ItemStack gun, int n) {
        if (n > 0) {
            gun.getOrCreateTag().putInt(TAG_SEEKER_LOADED, n);
        } else if (gun.getTag() != null) {
            gun.removeTagKey(TAG_SEEKER_LOADED);
        }
    }

    /** Balas que puede cargar: en cargadores compatibles o, si no usa cargador, en paquetes. */
    /** ¿Su munición tiene versión cinética? (todas las de balas: pistola, rifle, escopeta) */
    public boolean kineticCapable() {
        return com.bryanamaya.tecnocinetico.item.custom.KineticRounds.hasKinetic(stats.ammo().get());
    }

    /** ¿Usa Bala Normal / Bala Cinética (subfusil, revólver)? */
    public boolean pistolCalibre() {
        return stats.ammo().get() == com.bryanamaya.tecnocinetico.item.ModItems.STANDARD_ROUND.get();
    }

    protected int count(Player player) {
        if (!GunMagazines.magazineFed(this) && loadSeeker(player.getMainHandItem())) {
            return AmmoPackItem.available(player, seekerAmmo());
        }
        if (!GunMagazines.magazineFed(this)) {
            if (kineticCapable()) {
                ItemStack held = player.getMainHandItem();
                boolean kinetic = held.getItem() == this && getAmmo(held) > 0 ? com.bryanamaya.tecnocinetico.item.custom.KineticRounds.is(held) : com.bryanamaya.tecnocinetico.item.custom.KineticRounds.chooseFor(player, stats.ammo().get());
                return AmmoPackItem.available(player, com.bryanamaya.tecnocinetico.item.custom.KineticRounds.pack(stats.ammo().get(), kinetic));
            }
            return AmmoPackItem.available(player, stats.ammo().get());
        }
        int n = 0;
        for (ItemStack s : TacticalGear.ammoSources(player)) {
            if (GunMagazines.of(this).contains(s.getItem())) {
                n += MagazineItem.getRounds(s) * s.getCount();
            }
        }
        return n;
    }

    /** Una bala (carga bala a bala: escopetas y revólver; abre un paquete si hace falta). */
    protected boolean take(Player player) {
        ItemStack held = player.getMainHandItem();
        if (seekerAmmo() != null && held.getItem() == this) {
            boolean seeker = loadSeeker(held);
            if (seeker) {
                if (AmmoPackItem.take(player, seekerAmmo(), 1) > 0) {
                    com.bryanamaya.tecnocinetico.item.custom.KineticRounds.set(held, false);
                    com.bryanamaya.tecnocinetico.item.custom.KineticRounds.setSeeker(held, true);
                    return true;
                }
                return false;
            }
            com.bryanamaya.tecnocinetico.item.custom.KineticRounds.setSeeker(held, false);
        }
        if (kineticCapable()) {                                                          // un tipo de bala a la vez
            ItemStack gun = player.getMainHandItem();
            boolean kinetic = getAmmo(gun) > 0 ? com.bryanamaya.tecnocinetico.item.custom.KineticRounds.is(gun) : com.bryanamaya.tecnocinetico.item.custom.KineticRounds.chooseFor(player, stats.ammo().get());
            if (AmmoPackItem.take(player, com.bryanamaya.tecnocinetico.item.custom.KineticRounds.pack(stats.ammo().get(), kinetic), 1) > 0) {
                com.bryanamaya.tecnocinetico.item.custom.KineticRounds.set(gun, kinetic);
                return true;
            }
            return false;
        }
        return AmmoPackItem.take(player, stats.ammo().get(), 1) > 0;
    }

    private int takeFromMagazine(Player player, int want, ItemStack gun) {
        ItemStack best = ItemStack.EMPTY;
        // con balas dentro, solo cargadores del mismo tipo (si no, las que quedan cambiarían de normales a cinéticas)
        boolean loaded = getAmmo(gun) > 0;
        boolean gunKinetic = com.bryanamaya.tecnocinetico.item.custom.KineticRounds.is(gun);
        for (ItemStack s : TacticalGear.ammoSources(player)) {
            if (GunMagazines.of(this).contains(s.getItem()) && MagazineItem.getRounds(s) > MagazineItem.getRounds(best)
                    && (!loaded || MagazineItem.isKinetic(s) == gunKinetic)) {
                best = s;
            }
        }
        int rounds = MagazineItem.getRounds(best);
        if (rounds <= 0) {
            return 0;
        }
        int got = Math.min(want, rounds);
        com.bryanamaya.tecnocinetico.item.custom.KineticRounds.set(gun, MagazineItem.isKinetic(best));   // el arma toma el tipo del cargador
        ItemStack mag = best.getCount() > 1 ? best.split(1) : best;          // varios cargadores iguales apilados
        boolean magKinetic = MagazineItem.isKinetic(mag);
        int magSeekers = MagazineItem.getGuided(mag);
        if (seeksFromMagazine()) {
            setSeekerLoaded(gun, seekerLoaded(gun) + Math.min(got, magSeekers));   // las perseguidoras van arriba
        }
        MagazineItem.setContents(mag, rounds - got, Math.max(0, magSeekers - got));
        if (rounds - got > 0) {
            com.bryanamaya.tecnocinetico.item.custom.KineticRounds.set(mag, magKinetic);
        }
        if (mag != best) {
            TacticalGear.giveBackAmmo(player, mag);
        }
        TacticalGear.of(player).ifPresent(TacticalGear::setChanged);
        return got;
    }

    // ------------------------------------------------------------------ interfaz

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new com.bryanamaya.tecnocinetico.client.LongGunClientExtensions());
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * getAmmo(stack) / capacity(stack));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return isLoading(stack) ? 0xFFB13B : 0x46E3F5;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return repair.is(net.minecraft.world.item.Items.IRON_INGOT);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.tecnocinetico.ammo", getAmmo(stack), capacity(stack)).withStyle(ChatFormatting.AQUA));
        tooltip.add((GunMagazines.magazineFed(this)
                ? Component.translatable("tooltip.tecnocinetico.uses_magazine", GunMagazines.of(this).get(0).getDescription(),
                        stats.ammo().get().getDescription())
                : Component.translatable("tooltip.tecnocinetico.uses_ammo", stats.ammo().get().getDescription()))
                .withStyle(ChatFormatting.GRAY));
        for (WeaponModule m : WeaponModule.values()) {
            if (WeaponModule.has(stack, m)) {
                tooltip.add(Component.literal(" + ").append(m.displayName()).withStyle(ChatFormatting.GREEN));
            }
        }
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.DARK_GRAY));
    }
}
