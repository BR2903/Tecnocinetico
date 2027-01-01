package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.custom.GunAnimState;
import com.bryanamaya.tecnocinetico.item.custom.KineticPistolItem;
import com.bryanamaya.tecnocinetico.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Controles de la Pistola Cinética (solo cliente):
 * - Clic izquierdo: dispara (semiautomática: un disparo por clic). Con el cargador vacío, recarga sola.
 * - Clic derecho mantenido: apuntar con la mira (arma centrada, zoom, sin punto de mira, menos retroceso).
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class PistolInputHandler {

    private static final float AIM_SPEED = 0.34F;           // fracción por tick (≈3 ticks para apuntar)
    private static final float AIM_RECOIL_FACTOR = 0.6F;    // apuntando, el retroceso es menor

    /** ¿El botón de ataque estaba pulsado en el tick anterior? (para disparar solo al pulsar, no al mantener) */
    private static boolean attackHeld;

    /** Carga del Rifle de Riel (0 = sin cargar). */
    private static float railCharge;

    private PistolInputHandler() {}

    /** Carga actual del Rifle de Riel (0..1) para la animación. */
    public static float railCharge() {
        return railCharge;
    }

    private static boolean holdingCharge(LocalPlayer player) {
        return player != null && player.getMainHandItem().getItem() instanceof com.bryanamaya.tecnocinetico.item.weapon.LongGunItem g
                && g.action() == com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Action.CHARGE;
    }

    /** Pistola o arma larga (escopeta, rifle) en la mano principal. */
    static boolean holdingPistol(LocalPlayer player) {
        return player != null && !(player.getVehicle() instanceof com.bryanamaya.tecnocinetico.entity.ship.CoreFighterEntity) && (player.getMainHandItem().getItem() instanceof KineticPistolItem
                || player.getMainHandItem().getItem() instanceof com.bryanamaya.tecnocinetico.item.weapon.LongGunItem);
    }

    /** ¿Mira un mando de arena (válvula, cuadro, pisón)? Entonces el clic derecho lo usa aunque lleve un arma. */
    static boolean lookingAtControl() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                && com.bryanamaya.tecnocinetico.nether.ArenaControl.is(mc.level.getBlockState(hit.getBlockPos()));
    }

    /** Intercepta los clics: el izquierdo dispara y el derecho no hace nada más (apuntar va en el tick). */
    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!holdingPistol(mc.player) || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) {
            return;
        }
        if (event.isAttack()) {
            event.setCanceled(true);      // no golpear ni romper bloques
            event.setSwingHand(false);
            if (!attackHeld) {            // semiautomática
                attackHeld = true;
                if (holdingCharge(mc.player)) {
                    var g = (com.bryanamaya.tecnocinetico.item.weapon.LongGunItem) mc.player.getMainHandItem().getItem();
                    if (g.canFireNow(mc.player, mc.player.getMainHandItem())) {
                        railCharge = 0.001F;                                  // empieza a cargar; dispara al soltar
                        ModNetwork.CHANNEL.sendToServer(new ModNetwork.RailChargePacket());   // el servidor mide la carga
                        if (g instanceof com.bryanamaya.tecnocinetico.item.weapon.RailRifleItem) {
                            mc.player.playSound(com.bryanamaya.tecnocinetico.sound.ModSounds.ANCHOR_CHARGE.get(), 0.6F, 1.8F);
                        }
                    } else {
                        ModNetwork.CHANNEL.sendToServer(new ModNetwork.FirePistolPacket(false));   // vacío: recarga
                    }
                } else {
                    tryFire(mc.player);
                }
            }
        } else if (event.isUseItem() && !lookingAtControl()) {
            event.setCanceled(true);      // clic derecho = solo apuntar
            event.setSwingHand(false);
        }
    }

    /** Con la mira telescópica se ve muy de cerca: el mismo giro de cámara parecería enorme y se perdería el blanco. */
    private static float scopeKick() {
        return scoped() ? 0.45F : 1.0F;
    }

    private static void tryFire(LocalPlayer player) {
        boolean aimed = GunAnimState.aim > 0.5F;
        ItemStack pistol = player.getMainHandItem();
        if (pistol.getItem() instanceof com.bryanamaya.tecnocinetico.item.weapon.LongGunItem gun) {
            boolean spinning = gun instanceof com.bryanamaya.tecnocinetico.item.weapon.MinigunItem
                    && com.bryanamaya.tecnocinetico.item.weapon.MinigunItem.spin(pistol) < 1.0F;   // aún no dispara
            if (gun.canFireNow(player, pistol) && !spinning) {
                ClientWeaponEffects.markShot();
                float mult = 1.0F
                        * com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.recoilMultiplier(player)
                        * com.bryanamaya.tecnocinetico.gear.ExoClass.recoilFactor(player);
                mult *= Mth.lerp(GunAnimState.aim, 1.0F, AIM_RECOIL_FACTOR) * gun.recoilFactor(pistol, player);
                if (gun instanceof com.bryanamaya.tecnocinetico.item.weapon.FlamethrowerItem) {
                    GunAnimState.onShot(player.level().getGameTime(), 0.0F, 0.0F);   // sin retroceso: solo marca que dispara
                } else if (gun instanceof com.bryanamaya.tecnocinetico.item.weapon.MinigunItem) {
                    // minigun: no salta hacia arriba; tiembla en todas direcciones (la vibración la dibuja LongGunClientExtensions)
                    player.setXRot(player.getXRot() + (player.getRandom().nextFloat() - 0.5F) * 0.5F * mult);
                    player.setYRot(player.getYRot() + (player.getRandom().nextFloat() - 0.5F) * 0.5F * mult);
                    GunAnimState.onShot(player.level().getGameTime(), 0.0F, 0.0F);   // marca el disparo (pose de tiro, vainas)
                } else {
                    float view = mult * scopeKick();
                    player.setXRot(player.getXRot() - gun.stats().pitchKick() * view);
                    player.setYRot(player.getYRot() + (player.getRandom().nextFloat() - 0.5F) * gun.stats().yawKick() * view);
                    GunAnimState.onShot(player.level().getGameTime(), mult * (gun.action() == com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Action.AUTO ? .6F : 1.3F),
                            player.getRandom().nextFloat() * 2.0F - 1.0F);
                }
                player.getCooldowns().addCooldown(gun, gun.cooldown(pistol));
            }
            ModNetwork.CHANNEL.sendToServer(new ModNetwork.FirePistolPacket(aimed));
            return;
        }
        if (KineticPistolItem.canFireNow(player, pistol)) {
            // Predicción en el cliente: retroceso inmediato, sin esperar al servidor
            float mult = 1.0F
                        * com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.recoilMultiplier(player)
                        * com.bryanamaya.tecnocinetico.gear.ExoClass.recoilFactor(player);
            mult *= Mth.lerp(GunAnimState.aim, 1.0F, AIM_RECOIL_FACTOR);
            ClientWeaponEffects.markShot();
            player.setXRot(player.getXRot() - KineticPistolItem.pitchKick() * mult);
            player.setYRot(player.getYRot() + (player.getRandom().nextFloat() - 0.5F) * KineticPistolItem.yawKick() * mult);
            GunAnimState.onShot(player.level().getGameTime(), mult, player.getRandom().nextFloat() * 2.0F - 1.0F);
            player.getCooldowns().addCooldown(pistol.getItem(), (int) KineticPistolItem.shotCooldownTicks());
        }
        // El servidor dispara, o recarga automáticamente si el cargador está vacío
        ModNetwork.CHANNEL.sendToServer(new ModNetwork.FirePistolPacket(GunAnimState.aim > 0.5F));
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        attackHeld = mc.options.keyAttack.isDown();
        // Rifle de Riel: carga mientras se mantiene el clic; al soltar, dispara con la carga alcanzada
        if (railCharge > 0) {
            if (!holdingCharge(player) || mc.screen != null) {
                railCharge = 0;
                if (player != null && mc.getConnection() != null) {                     // al salir del mundo ya no hay a quién avisar
                    ModNetwork.CHANNEL.sendToServer(new ModNetwork.FireChargedPacket(false, 0));
                }
            } else if (attackHeld) {
                railCharge = Math.min(1.0F, railCharge + 1.0F / ((com.bryanamaya.tecnocinetico.item.weapon.LongGunItem) player.getMainHandItem().getItem()).fullCharge(player.getMainHandItem()));
                int bars = Math.round(railCharge * 10);
                var own = ((com.bryanamaya.tecnocinetico.item.weapon.LongGunItem) player.getMainHandItem().getItem()).chargeText(player, player.getMainHandItem(), railCharge);
                player.displayClientMessage(own != null ? own : net.minecraft.network.chat.Component.literal("▮".repeat(bars) + "▯".repeat(10 - bars))
                        .withStyle(railCharge >= 1.0F ? net.minecraft.ChatFormatting.AQUA : railCharge
                                >= com.bryanamaya.tecnocinetico.item.weapon.RailRifleItem.MIN_CHARGE
                                ? net.minecraft.ChatFormatting.DARK_AQUA : net.minecraft.ChatFormatting.DARK_GRAY), true);
            } else {
                var g = (com.bryanamaya.tecnocinetico.item.weapon.LongGunItem) player.getMainHandItem().getItem();
                if (railCharge < g.minCharge() || g instanceof com.bryanamaya.tecnocinetico.item.weapon.HeavyLauncherItem h
                        && h.aim(player, player.getMainHandItem()).problem() != com.bryanamaya.tecnocinetico.item.weapon.HeavyLauncherItem.Problem.NONE) {
                    ModNetwork.CHANNEL.sendToServer(new ModNetwork.FireChargedPacket(false, 0));
                    if (g instanceof com.bryanamaya.tecnocinetico.item.weapon.HeavyLauncherItem) {
                        player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.tecnocinetico.nuke.cancelled").withStyle(net.minecraft.ChatFormatting.GRAY), true);
                    }
                } else {
                    float mult = 1.0F
                            * com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.recoilMultiplier(player)
                            * Mth.lerp(GunAnimState.aim, 1.0F, AIM_RECOIL_FACTOR) * railCharge;
                    ClientWeaponEffects.markShot();
                    player.setXRot(player.getXRot() - g.stats().pitchKick() * mult * scopeKick());
                    GunAnimState.onShot(player.level().getGameTime(), mult * 1.6F, player.getRandom().nextFloat() * 2.0F - 1.0F);
                    player.getCooldowns().addCooldown(g, g.cooldown(player.getMainHandItem()));
                    ModNetwork.CHANNEL.sendToServer(new ModNetwork.FireChargedPacket(GunAnimState.aim > 0.5F, railCharge));
                }
                railCharge = 0;
            }
        }
        // automático (Subfusil): dispara mientras se mantiene el clic
        if (attackHeld && player != null && mc.screen == null
                && player.getMainHandItem().getItem() instanceof com.bryanamaya.tecnocinetico.item.weapon.LongGunItem g
                && g.action() == com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Action.AUTO
                && g.canFireNow(player, player.getMainHandItem())) {
            tryFire(player);
        }

        boolean aiming = (holdingPistol(player) || LanceInput.holdingLance(player)) && mc.screen == null && mc.options.keyUse.isDown()
                && !(LanceInput.holdingLance(player) && com.bryanamaya.tecnocinetico.item.weapon.ThermalLanceItem.reloading(player.getMainHandItem()))
                && !KineticPistolItem.isReloading(player.getMainHandItem())
                && !com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.isLoading(player.getMainHandItem());
        GunAnimState.prevAim = GunAnimState.aim;
        float target = aiming ? 1.0F : 0.0F;
        GunAnimState.aim = Mth.approach(GunAnimState.aim, target, AIM_SPEED * (player == null ? 1.0F : ExoModuleClient.aimSpeedFactor(player)));
    }

    /** Zoom al apuntar. */
    @SubscribeEvent
    public static void onFov(ComputeFovModifierEvent event) {
        float aim = GunAnimState.aim;
        var held = event.getPlayer().getMainHandItem();
        if (aim > 0 && held.getItem() instanceof com.bryanamaya.tecnocinetico.item.weapon.ThermalLanceItem) {
            event.setNewFovModifier(event.getNewFovModifier() * Mth.lerp(aim, 1.0F, 0.8F));
        }
        if (aim > 0 && (held.getItem() instanceof KineticPistolItem || held.getItem() instanceof com.bryanamaya.tecnocinetico.item.weapon.LongGunItem)) {
            float zoom = held.getItem() instanceof com.bryanamaya.tecnocinetico.item.weapon.LongGunItem g ? g.zoom(held) : KineticPistolItem.aimZoom(held);
            event.setNewFovModifier(event.getNewFovModifier() * Mth.lerp(aim, 1.0F, zoom));
        }
    }

    /** Al apuntar se usan las miras del arma: se oculta el punto de mira de la pantalla. Con mira telescópica: visor. */
    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Pre event) {
        if (event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id()) && GunAnimState.aim > 0.5F
                && (holdingPistol(Minecraft.getInstance().player) || LanceInput.holdingLance(Minecraft.getInstance().player))) {
            event.setCanceled(true);
            if (scoped()) {
                drawScope(event.getGuiGraphics(), event.getWindow().getGuiScaledWidth(), event.getWindow().getGuiScaledHeight());
            }
        }
    }

    private static final net.minecraft.resources.ResourceLocation SCOPE = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(com.bryanamaya.tecnocinetico.Tecnocinetico.MOD_ID, "textures/gui/sniper_scope.png");

    /** ¿Apuntando del todo con un rifle con Mira Telescópica? */
    public static boolean scoped() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && GunAnimState.aim > 0.9F && mc.options.getCameraType().isFirstPerson()
                && com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.hasScope(mc.player.getMainHandItem())
                && mc.player.getMainHandItem().getItem() instanceof com.bryanamaya.tecnocinetico.item.weapon.LongGunItem;
    }

    /**
     * Visor a pantalla completa: la óptica (textura {@code gui/sniper_scope.png}, de tools/scope_gen.py: negro fuera,
     * sombra del tubo, reflejo) y encima la retícula dibujada a resolución real de la ventana para que las líneas sean
     * finas: cruz fina con postes gruesos por fuera, puntos de telémetro en cada brazo, escala de caída bajo el centro y
     * un punto central ámbar iluminado. Con el retroceso, el visor entero se desplaza un poco.
     */
    private static void drawScope(net.minecraft.client.gui.GuiGraphics g, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        double gs = mc.getWindow().getGuiScale();
        int W = mc.getWindow().getWidth(), H = mc.getWindow().getHeight();
        long tick = mc.level == null ? 0 : mc.level.getGameTime();
        float since = GunAnimState.ticksSinceShot(tick, mc.getFrameTime());
        float kick = since >= 0 && since < 6 ? (float) Math.exp(-since * .8F) : 0;
        int size = Math.min(W, H) * 19 / 20;
        int cx = W / 2, cy = H / 2 - Math.round(kick * size * .05F);
        int x = cx - size / 2, y = cy - size / 2;
        int u = Math.max(1, size / 400);                                   // grosor de línea fina (píxeles reales)
        g.pose().pushPose();
        g.pose().scale((float) (1 / gs), (float) (1 / gs), 1);
        // óptica
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        // retícula (antes que la sombra del tubo, que la tapa en el borde)
        int ink = 0xF0080808, r = size / 2;
        int gap = size / 60;
        g.fill(cx - r, cy - u / 2, cx - gap, cy - u / 2 + u, ink);                 // cruz fina
        g.fill(cx + gap, cy - u / 2, cx + r, cy - u / 2 + u, ink);
        g.fill(cx - u / 2, cy - r, cx - u / 2 + u, cy - gap, ink);
        g.fill(cx - u / 2, cy + gap, cx - u / 2 + u, cy + r, ink);
        int post = r * 11 / 20, pt = Math.max(3, u * 4);                         // postes gruesos por fuera
        g.fill(cx - r, cy - pt / 2, cx - post, cy - pt / 2 + pt, ink);
        g.fill(cx + post, cy - pt / 2, cx + r, cy - pt / 2 + pt, ink);
        g.fill(cx - pt / 2, cy + post, cx - pt / 2 + pt, cy + r, ink);
        g.fill(cx - pt / 2, cy - r, cx - pt / 2 + pt, cy - post, ink);
        int step = post / 5, dot = Math.max(2, u * 3);                            // puntos de telémetro
        for (int k = 1; k < 5; k++) {
            int o = k * step;
            g.fill(cx - o - dot / 2, cy - dot / 2, cx - o - dot / 2 + dot, cy - dot / 2 + dot, ink);
            g.fill(cx + o - dot / 2, cy - dot / 2, cx + o - dot / 2 + dot, cy - dot / 2 + dot, ink);
            g.fill(cx - dot / 2, cy - o - dot / 2, cx - dot / 2 + dot, cy - o - dot / 2 + dot, ink);
            g.fill(cx - dot / 2, cy + o - dot / 2, cx - dot / 2 + dot, cy + o - dot / 2 + dot, ink);
        }
        for (int k = 1; k <= 4; k++) {                                           // escala de caída (marcas cortas)
            int yy = cy + k * step / 2 + step / 4, half = step * (5 - k) / 10;
            g.fill(cx - half, yy, cx - u, yy + u, ink);
            g.fill(cx + u, yy, cx + half, yy + u, ink);
        }
        int c = Math.max(3, size / 220);                                            // punto central iluminado (ámbar)
        g.fill(cx - c, cy - c, cx + c, cy + c, 0xFF1A0E00);
        g.fill(cx - c + Math.max(1, u / 2), cy - c + Math.max(1, u / 2), cx + c - Math.max(1, u / 2), cy + c - Math.max(1, u / 2), 0xFFFFB020);
        g.flush();
        // fill() desactiva la mezcla al vaciar su lote: sin volver a activarla la textura sale opaca (todo oscuro)
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        g.blit(SCOPE, x, y, 0, 0.0F, 0.0F, size, size, size, size);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        g.fill(0, 0, W, y, 0xFF000000);
        g.fill(0, y + size, W, H, 0xFF000000);
        g.fill(0, y, x, y + size, 0xFF000000);
        g.fill(x + size, y, W, y + size, 0xFF000000);
        g.pose().popPose();
    }

    /** Mirando por la mira telescópica no se dibuja el arma. */
    @SubscribeEvent
    public static void onRenderHand(net.minecraftforge.client.event.RenderHandEvent event) {
        if (scoped()) {
            event.setCanceled(true);
        }
    }
}
