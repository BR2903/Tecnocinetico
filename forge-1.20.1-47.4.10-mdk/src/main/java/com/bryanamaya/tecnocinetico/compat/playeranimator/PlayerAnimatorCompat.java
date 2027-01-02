package com.bryanamaya.tecnocinetico.compat.playeranimator;

import com.bryanamaya.tecnocinetico.entity.ship.CoreFighterEntity;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

/**
 * Convivencia con los mods de animaciones del jugador basados en playerAnimator (Custom Player Animations...): animan
 * también los brazos y, con un arma del mod, dejaría de apuntar al frente al andar o correr. Dos capas por jugador: la
 * primera de todas apunta la postura normal de Minecraft y la última la devuelve a los brazos (o al cuerpo entero dentro
 * del caza, que coloca él mismo al piloto). Piernas y torso siguen con la animación nueva.
 * <p>
 * Solo se carga si playerAnimator está instalado. No afecta a la primera persona (playerAnimator no anima ahí).
 */
public final class PlayerAnimatorCompat {

    /** Por encima de las animaciones de movimiento y por debajo de los gestos (Emotecraft usa 1000). */
    private static final int FIRST = Integer.MIN_VALUE, LAST = 900;

    private PlayerAnimatorCompat() {}

    public static void register() {
        PlayerAnimationAccess.REGISTER_ANIMATION_EVENT.register((player, stack) -> {
            VanillaPose pose = new VanillaPose(player);
            stack.addAnimLayer(FIRST, pose);
            stack.addAnimLayer(LAST, new Restore(pose));
        });
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(PlayerAnimatorCompat::guardFades);
    }

    private static boolean warned;

    /** Cada tic, también con los jugadores que no se ven: evita el cierre por transiciones acumuladas. */
    private static void guardFades(net.minecraftforge.event.TickEvent.ClientTickEvent event) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END || level == null) {
            return;
        }
        for (AbstractClientPlayer p : level.players()) {
            if (FadeGuard.trim(PlayerAnimationAccess.getPlayerAnimLayer(p)) > 0 && !warned) {
                warned = true;
                com.bryanamaya.tecnocinetico.Tecnocinetico.LOGGER.warn("Transiciones de animación acumuladas en {}: recortadas (se avisa una vez)",
                        p.getScoreboardName());
            }
        }
    }

    private enum Keep { NOTHING, ARMS, ALL }

    private static Keep keep(AbstractClientPlayer p) {
        if (p.getVehicle() instanceof CoreFighterEntity) {
            return Keep.ALL;
        }
        if (p.isVisuallySwimming() || p.isFallFlying() || p.isSleeping()) {
            return Keep.NOTHING;                                                    // nadando o a gatas: los brazos, libres
        }
        if (com.bryanamaya.tecnocinetico.client.ShieldClientExtensions.raised(p.getOffhandItem(), p)
                && p.getOffhandItem().getItem() instanceof com.bryanamaya.tecnocinetico.item.weapon.HydraulicShieldItem) {
            return Keep.ARMS;                                                       // cubriéndose o empujando con el Escudo Hidráulico
        }
        ItemStack held = p.getMainHandItem();
        if (held.getItem() instanceof com.bryanamaya.tecnocinetico.item.weapon.RebarPikeItem) {
            return Keep.ARMS;                                                       // su estocada, no el tajo del otro mod
        }
        if (!held.isEmpty() && IClientItemExtensions.of(held).getArmPose(p, InteractionHand.MAIN_HAND, held) == HumanoidModel.ArmPose.CROSSBOW_HOLD) {
            return Keep.ARMS;                                                       // armas y herramientas a dos manos
        }
        return p.isUsingItem() && p.getUseItem().getUseAnimation() == UseAnim.SPEAR
                && p.getUseItem().getItem() instanceof com.bryanamaya.tecnocinetico.item.weapon.KineticGrenadeItem ? Keep.ARMS : Keep.NOTHING;
    }

    /** Capa del fondo: recibe la postura de Minecraft antes que nadie y la guarda. */
    private static final class VanillaPose implements IAnimation {
        private final AbstractClientPlayer player;
        private final Map<String, Map<TransformType, Vec3f>> saved = new HashMap<>();
        private Keep keep = Keep.NOTHING;

        private VanillaPose(AbstractClientPlayer player) {
            this.player = player;
        }

        @Override
        public boolean isActive() {
            return keep != Keep.NOTHING;
        }

        @Override
        public void setupAnim(float tickDelta) {                                    // una vez por fotograma, antes de colocar las partes
            keep = keep(player);
        }

        @Override
        public @NotNull Vec3f get3DTransform(@NotNull String part, @NotNull TransformType type, float tickDelta, @NotNull Vec3f value) {
            saved.computeIfAbsent(part, k -> new HashMap<>()).put(type, value);
            return value;
        }
    }

    /** Capa de arriba: devuelve lo guardado en las partes que manda el objeto que se lleva. */
    private record Restore(VanillaPose pose) implements IAnimation {

        @Override
        public boolean isActive() {
            return pose.isActive();
        }

        @Override
        public void setupAnim(float tickDelta) {}

        @Override
        public @NotNull Vec3f get3DTransform(@NotNull String part, @NotNull TransformType type, float tickDelta, @NotNull Vec3f value) {
            boolean arm = part.equals("rightArm") || part.equals("leftArm");
            // en los brazos no se toca la posición: el hombro sigue al torso animado
            if (pose.keep == Keep.ALL || arm && type != TransformType.POSITION) {
                Vec3f vanilla = pose.saved.getOrDefault(part, Map.of()).get(type);
                return vanilla == null ? value : vanilla;
            }
            return value;
        }
    }
}
