package com.bryanamaya.tecnocinetico.client.fp;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.item.weapon.LongGunItem;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Primera persona de las armas animadas por piezas (estilo armas realistas): se cancela el dibujo normal de la mano y
 * se dibujan los dos brazos del jugador y el arma pieza a pieza ({@link FpDraw}), con la animación de cada arma.
 * Solo presentación: el servidor sigue decidiendo disparos y recargas; aquí solo se leen la munición y la recarga del
 * NBT del objeto. Con la mano principal izquierda se usa el dibujo anterior (el modelo entero).
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID, value = Dist.CLIENT)
public final class FirstPersonGuns {

    /** Animación de un arma. */
    public interface Animator {
        void render(FpDraw d, State s, float now, float partialTick, float equip);

        List<ResourceLocation> models();
    }

    private static final Map<Supplier<Item>, Animator> ANIMATORS = Map.ofEntries(   // ofEntries: Map.of admite como mucho 10
            Map.entry(ModItems.REVOLVER::get, new RevolverFp()),
            Map.entry(ModItems.PIPE_SHOTGUN::get, new ShotgunFp()),
            Map.entry(ModItems.BOLT_RIFLE::get, new BoltRifleFp()),
            Map.entry(ModItems.PUMP_SHOTGUN::get, new PumpShotgunFp()),
            Map.entry(ModItems.SEMI_RIFLE::get, new SemiRifleFp()),
            Map.entry(ModItems.KINETIC_SMG::get, new SmgFp()),
            Map.entry(ModItems.ROCKET_LAUNCHER::get, new RocketLauncherFp()),
            Map.entry(ModItems.HARPOON_GUN::get, new HarpoonGunFp()),
            Map.entry(ModItems.ASSAULT_RIFLE::get, new AssaultRifleFp()),
            Map.entry(ModItems.KINETIC_SNIPER::get, new SniperFp()),
            Map.entry(ModItems.LIGHT_MACHINE_GUN::get, new LmgFp()),
            Map.entry(ModItems.FLAMETHROWER::get, new FlamethrowerFp()),
            Map.entry(ModItems.GRENADE_LAUNCHER::get, new GrenadeLauncherFp()),
            Map.entry(ModItems.MINIGUN::get, new MinigunFp()),
            Map.entry(ModItems.RAIL_RIFLE::get, new RailRifleFp()),
            Map.entry(ModItems.PULSE_CANNON::get, new PulseCannonFp()),
            Map.entry(ModItems.SINGULARITY_RIFLE::get, new SingularityRifleFp()),
            Map.entry(ModItems.HEAVY_LAUNCHER::get, new HeavyLauncherFp()),
            Map.entry(ModItems.VOID_EMITTER::get, new VoidEmitterFp()),
            Map.entry(ModItems.ANTIMATTER_RIFLE::get, new AntimatterRifleFp()),
            Map.entry(ModItems.GRAVITY_SHOTGUN::get, new GravityShotgunFp()),
            Map.entry(ModItems.ARC_CASTER::get, new ArcCasterFp()),
            Map.entry(ModItems.KINETIC_PISTOL::get, new KineticPistolFp()),
            Map.entry(ModItems.COMPOUND_BOW::get, new CompoundBowFp()),
            Map.entry(ModItems.KINETIC_BLADE::get, MeleeFp.blade(2.6F)),
            Map.entry(ModItems.KINETIC_GLOVES::get, new GlovesFp()),
            Map.entry(ModItems.DREDGER_CLAW::get, new DredgerClawFp()),
            Map.entry(ModItems.SCRAP_MACHETE::get, MeleeFp.blade(2.7F)),
            Map.entry(ModItems.REBAR_PIKE::get, MeleeFp.pike()),
            Map.entry(ModItems.KINETIC_HAMMER::get, MeleeFp.hammer()),
            Map.entry(ModItems.CHAINSAW::get, PoweredToolFp.chainsaw()),
            Map.entry(ModItems.COMBUSTION_DRILL::get, PoweredToolFp.drill()),
            Map.entry(ModItems.THERMAL_LANCE::get, PoweredToolFp.lance()),
            Map.entry(ModItems.GRENADE::get, GrenadeFp.grenade()),
            Map.entry(ModItems.KINETIC_GRENADE::get, GrenadeFp.kinetic()));

    private FirstPersonGuns() {}

    /** Modelos de las piezas, para registrarlos como modelos adicionales. */
    public static List<ResourceLocation> models() {
        return java.util.stream.Stream.concat(ANIMATORS.values().stream().flatMap(a -> a.models().stream()), ShieldFp.MODELS.stream()).toList();
    }

    static Animator animator(ItemStack stack) {
        for (var e : ANIMATORS.entrySet()) {
            if (stack.is(e.getKey().get())) {
                return e.getValue();
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || mc.level == null || player.getMainArm() != HumanoidArm.RIGHT) {
            return;
        }
        ItemStack main = player.getMainHandItem();
        Animator anim = animator(main);
        ItemStack off = player.getOffhandItem();
        if (event.getHand() == InteractionHand.OFF_HAND && off.is(ModItems.HYDRAULIC_SHIELD.get())
                && !com.bryanamaya.tecnocinetico.item.weapon.HydraulicShieldItem.needsBothHands(main)) {
            event.setCanceled(true);
            ShieldFp.render(new FpDraw(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), off, player),
                    mc.level.getGameTime() + event.getPartialTick(), event.getEquipProgress());
            return;
        }
        if (anim == null) {
            return;
        }
        event.setCanceled(true);                                   // tampoco se dibuja lo de la otra mano: la usa el arma
        if (event.getHand() != InteractionHand.MAIN_HAND || com.bryanamaya.tecnocinetico.client.PistolInputHandler.scoped()) {
            return;
        }
        float pt = event.getPartialTick();
        float now = mc.level.getGameTime() + pt;
        State s = STATE.update(main, now);
        FpDraw d = new FpDraw(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), main, player);
        anim.render(d, s, now, pt, event.getEquipProgress());
    }

    // ------------------------------------------------------------------ estado de la animación (solo el jugador local)

    private static final State STATE = new State();

    /** Al salir del mundo. */
    public static void reset() {
        STATE.item = null;
    }

    /**
     * Lo que la animación necesita recordar entre fotogramas: cuándo empezó y terminó la recarga, el giro del tambor
     * (sube 60° con cada bala que sale o entra) y la mezcla de la pose de sprint.
     */
    public static final class State {
        Item item;
        boolean loading;
        public float loadStart = -1000, loadEnd = -1000;
        public int ammo;
        /** Balas que había al empezar la recarga (las demás eran vainas gastadas: salen expulsadas). */
        public int ammoAtStart;
        public float spinTarget, spin, sprint;
        long lastShot = Long.MIN_VALUE;
        float last;

        State update(ItemStack stack, float now) {
            boolean pistol = stack.getItem() instanceof com.bryanamaya.tecnocinetico.item.custom.KineticPistolItem;
            int ammoNow = pistol ? com.bryanamaya.tecnocinetico.item.custom.KineticPistolItem.getAmmo(stack) : LongGunItem.getAmmo(stack);
            boolean loadingNow = pistol ? com.bryanamaya.tecnocinetico.item.custom.KineticPistolItem.isReloading(stack) : LongGunItem.isLoading(stack);
            if (item != stack.getItem() || now < last - 40) {     // otra arma (o el reloj del mundo saltó): sin restos
                item = stack.getItem();
                loading = loadingNow;
                loadStart = loadEnd = -1000;
                ammo = ammoNow;
                spinTarget = spin = 0;
                sprint = 0;
                last = now;
            }
            if (loadingNow && !loading) {
                loadStart = now;
                ammoAtStart = ammoNow;
            } else if (!loadingNow && loading) {
                loadEnd = now;
            }
            loading = loadingNow;
            if (ammoNow != ammo) {                                 // salió o entró una bala: el tambor gira una recámara
                spinTarget += 60F * Math.min(6, Math.abs(ammoNow - ammo));
                ammo = ammoNow;
            }
            float dt = Mth.clamp(now - last, 0, 5);
            last = now;
            spin += (spinTarget - spin) * (1 - (float) Math.exp(-dt * 0.9F));
            if (Math.abs(spinTarget - spin) < 0.05F) {
                spin = spinTarget;
            }
            if (spinTarget > 3600) {                               // que no crezca sin fin (múltiplo de 360)
                spinTarget -= 3600;
                spin -= 3600;
            }
            var p = Minecraft.getInstance().player;
            // al disparar corriendo, el arma sube de golpe a la posición de tiro y no vuelve a bajar hasta un poco después
            long shot = com.bryanamaya.tecnocinetico.item.custom.GunAnimState.lastShotTick;
            if (shot != lastShot) {
                lastShot = shot;
                sprint = 0;
            }
            boolean shotRecently = now - shot < 20;
            boolean sprinting = p != null && p.isSprinting() && !loading && !shotRecently;
            sprint += ((sprinting ? 1 : 0) - sprint) * (1 - (float) Math.exp(-dt * 0.35F));
            return this;
        }

        /** Apertura del arma para recargar (0 cerrada, 1 abierta): abre al empezar y cierra al terminar. */
        public float open(float now, float openTicks, float closeTicks) {
            if (loading) {
                return smooth((now - loadStart) / openTicks);
            }
            return loadEnd > loadStart ? 1 - smooth((now - loadEnd) / closeTicks) : 0;
        }

        public boolean loading() {
            return loading;
        }
    }

    public static float smooth(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }
}
