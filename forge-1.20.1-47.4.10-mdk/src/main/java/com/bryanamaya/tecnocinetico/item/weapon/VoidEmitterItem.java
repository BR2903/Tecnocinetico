package com.bryanamaya.tecnocinetico.item.weapon;

import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.custom.VoidBubbleEntity;
import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;
import com.bryanamaya.tecnocinetico.util.ParticleShapes;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Emisor de Vacío (tier 4): no hace daño. Crea una {@link VoidBubbleEntity burbuja} que para los proyectiles enemigos y deja
 * flotando a los enemigos. Clic izquierdo, alrededor de quien lo usa; clic derecho, donde mira (hasta 24 bloques): en este objeto
 * {@code aiming} significa eso, no se apunta. Sin receta hasta que exista su dimensión.
 */
public class VoidEmitterItem extends LongGunItem {

    private static final DustParticleOptions STREAK = new DustParticleOptions(new Vector3f(0.77F, 0.69F, 0.96F), 1.1F);

    public VoidEmitterItem(Stats stats, Properties properties) {
        super(WeaponModule.Family.HEAVY, Action.SEMI, stats, properties);               // sin módulos propios por ahora
    }

    @Override
    protected boolean canReloadNow(ItemStack gun) {
        return getAmmo(gun) <= 0;                                                       // la cápsula solo se cambia agotada
    }

    @Override
    protected int boxRefill(Player player, ItemStack gun) {
        if (player.getAbilities().instabuild || getAmmo(gun) <= 0 && take(player)) {
            return capacity(gun) - getAmmo(gun);
        }
        return 0;
    }

    @Override
    protected void shoot(Level level, ServerPlayer player, ItemStack gun, boolean aiming, float charge) {
        ServerLevel server = (ServerLevel) level;
        Vec3 at = player.position().add(0, player.getBbHeight() * 0.5, 0);
        if (aiming) {
            Vec3 eye = player.getEyePosition(), end = eye.add(player.getLookAngle().scale(range(gun)));
            var block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            end = block.getLocation();
            var hit = ProjectileUtil.getEntityHitResult(level, player, eye, end, new AABB(eye, end).inflate(1.0D),
                    e -> e instanceof LivingEntity && !(e instanceof Player) && e.isPickable() && !player.isPassengerOfSameVehicle(e), 0.4F);
            if (hit != null) {
                end = hit.getEntity().getBoundingBox().getCenter();
            } else if (block.getType() != HitResult.Type.MISS) {
                end = end.add(Vec3.atLowerCornerOf(block.getDirection().getNormal()));   // no enterrada en el bloque
            }
            at = end;
            ParticleShapes.line(server, STREAK, WeaponEffects.muzzle(player, gun, false), at, (int) Math.max(4, at.distanceTo(eye) * 3));
        }
        // una por jugador: la nueva sustituye a la anterior
        for (var e : server.getEntities(ModEntities.VOID_BUBBLE.get(), b -> player.getUUID().equals(b.owner()))) {
            e.discard();
        }
        VoidBubbleEntity bubble = new VoidBubbleEntity(server, at, player.getUUID());
        server.addFreshEntity(bubble);
    }
}
