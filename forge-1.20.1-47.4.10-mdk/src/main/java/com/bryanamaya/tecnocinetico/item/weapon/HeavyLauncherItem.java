package com.bryanamaya.tecnocinetico.item.weapon;

import com.bryanamaya.tecnocinetico.entity.custom.NuclearStrikeEntity;
import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Lanzamisiles Pesado (tier 5): solo carga el Misil Nuclear. Mantener el clic {@link #ARM} ticks lo arma mientras se marca un punto;
 * al soltar, el misil sube y cae ahí ({@link NuclearStrikeEntity}). Soltar antes lo cancela sin gastar nada. Necesita cielo abierto
 * encima y un blanco a {@link #MIN_RANGE} bloques o más. Sin receta hasta que exista su dimensión.
 */
public class HeavyLauncherItem extends LongGunItem {

    public static final int ARM = 60;
    public static final double MIN_RANGE = 30.0D;

    public enum Problem {
        NONE, ROOF, FAR, CLOSE
    }

    /** A dónde caería el misil ahora mismo (null si no mira a nada) y por qué no se puede, si no se puede. */
    public record Aim(@javax.annotation.Nullable BlockHitResult hit, Problem problem) {}

    public HeavyLauncherItem(Stats stats, Properties properties) {
        super(WeaponModule.Family.ROCKET, Action.CHARGE, stats, properties);
    }

    /** Igual en cliente y servidor: el cliente avisa y el servidor decide. */
    public Aim aim(Player p, ItemStack gun) {
        Level level = p.level();
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getBlockX(), p.getBlockZ());
        if (p.getEyeY() < top) {                                                        // no es canSeeSky: el End no tiene luz de cielo
            return new Aim(null, Problem.ROOF);
        }
        Vec3 eye = p.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(range(gun))), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, p));
        if (hit.getType() == HitResult.Type.MISS) {
            return new Aim(null, Problem.FAR);
        }
        return new Aim(hit, hit.getLocation().subtract(eye).horizontalDistance() < MIN_RANGE ? Problem.CLOSE : Problem.NONE);
    }

    /** También en creativo hay que cargarlo (gratis): la ojiva solo se ve si de verdad está dentro. */
    @Override
    public boolean canFireNow(Player player, ItemStack gun) {
        return getAmmo(gun) > 0 && super.canFireNow(player, gun);
    }

    @Override
    public int fullCharge(ItemStack gun) {
        return ARM;
    }

    @Override
    public float minCharge() {
        return 1.0F;
    }

    @Override
    public void chargeStarted(ServerPlayer p, ItemStack gun) {
        if (canFireNow(p, gun) && !isLoading(gun)) {
            NuclearStrikeEntity.cancel(p);
            p.serverLevel().addFreshEntity(NuclearStrikeEntity.arming(p.serverLevel(), p));
        }
    }

    @Override
    public void chargeCancelled(ServerPlayer p) {
        NuclearStrikeEntity.cancel(p);
    }

    @Override
    public Component chargeText(Player p, ItemStack gun, float charge) {
        Problem problem = aim(p, gun).problem();
        if (problem != Problem.NONE) {
            return Component.translatable("message.tecnocinetico.nuke." + problem.name().toLowerCase(java.util.Locale.ROOT), (int) MIN_RANGE).withStyle(ChatFormatting.RED);
        }
        int bars = Mth.floor(charge * 10);
        return charge >= 1 ? Component.translatable("message.tecnocinetico.nuke.ready").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                : Component.translatable("message.tecnocinetico.nuke.arming", "▮".repeat(bars) + "▯".repeat(10 - bars)).withStyle(ChatFormatting.GOLD);
    }

    @Override
    protected boolean canReloadNow(ItemStack gun) {
        return getAmmo(gun) <= 0;
    }

    @Override
    protected int boxRefill(Player player, ItemStack gun) {
        return player.getAbilities().instabuild || getAmmo(gun) <= 0 && take(player) ? capacity(gun) - getAmmo(gun) : 0;
    }

    @Override
    public void tryFire(ServerPlayer player, boolean aiming, float charge) {
        ItemStack gun = player.getMainHandItem();
        if (gun.getItem() == this && WeaponTiers.canUse(player, this)) {
            if (getAmmo(gun) <= 0) {
                NuclearStrikeEntity.cancel(player);
                startReload(player, gun);
                return;
            }
            Problem problem = aim(player, gun).problem();
            if (charge < minCharge() || problem != Problem.NONE) {                       // no gasta el misil
                NuclearStrikeEntity.cancel(player);
                return;
            }
        }
        super.tryFire(player, aiming, charge);
        NuclearStrikeEntity.cancel(player);                                             // si no llegó a salir, fuera la marca
    }

    @Override
    protected void shoot(Level level, ServerPlayer player, ItemStack gun, boolean aiming, float charge) {
        BlockHitResult hit = aim(player, gun).hit();
        if (hit != null) {
            NuclearStrikeEntity.launch((ServerLevel) level, player, hit, WeaponEffects.muzzle(player, gun, aiming), damage(gun));
            if (player.getAbilities().instabuild) {
                setAmmo(gun, 0);
            }
        }
    }
}
