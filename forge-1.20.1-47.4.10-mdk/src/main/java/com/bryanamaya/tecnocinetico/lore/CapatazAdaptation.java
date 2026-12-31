package com.bryanamaya.tecnocinetico.lore;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.item.weapon.WeaponDamage;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.UUID;

/**
 * El Capataz copia al jugador (usuario, 2026-12-22): cuenta cómo mata (a distancia, cuerpo a cuerpo, con explosivos) y
 * cuánto vuela, y los mobs de Lote que aparecen cerca de él salen preparados contra ese estilo. Cada estilo tiene dos
 * niveles; los de muertes solo cuentan si son al menos un 25 % de todas (lo que el jugador hace de verdad).
 * <ul>
 * <li>Distancia: blindaje (+3/+6 de armadura, casco y peto de chatarra a nivel 2) y -25 % de daño de proyectiles y balas.</li>
 * <li>Cuerpo a cuerpo: más vida (+4/+8), resistencia al empuje y -20 % del daño cuerpo a cuerpo; machete a nivel 2.</li>
 * <li>Explosivos: -40 % / -70 % de daño de explosiones.</li>
 * <li>Vuelo: al aparecer un Lote cerca de quien vuela, a veces llega con un dron (8 % / 15 %, máx. 3 drones cerca).</li>
 * </ul>
 * Coste: unos contadores por jugador y una búsqueda del jugador más cercano cuando aparece un Lote. En multijugador,
 * cada Lote se adapta al jugador más cercano.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class CapatazAdaptation {

    public enum Style {
        RANGED("KillsRanged", 40, 150, CapatazVoice.Note.COPIED_RANGED),
        MELEE("KillsMelee", 40, 150, CapatazVoice.Note.COPIED_MELEE),
        EXPLOSIVE("KillsExplosive", 25, 100, CapatazVoice.Note.COPIED_EXPLOSIVE),
        FLIGHT("FlightSeconds", 300, 1500, CapatazVoice.Note.COPIED_FLIGHT);

        public final String key;
        public final int level1, level2;
        public final CapatazVoice.Note note;

        Style(String key, int level1, int level2, CapatazVoice.Note note) {
            this.key = key;
            this.level1 = level1;
            this.level2 = level2;
            this.note = note;
        }
    }

    public static final String ADAPTED = "TecnocineticoAdapted";
    static final double RANGE = 48.0D;
    private static final UUID ARMOR = UUID.fromString("6f0c1d1e-2a7b-4c51-9d3e-1a2b3c4d5e61"),
            HEALTH = UUID.fromString("6f0c1d1e-2a7b-4c51-9d3e-1a2b3c4d5e62"),
            KNOCKBACK = UUID.fromString("6f0c1d1e-2a7b-4c51-9d3e-1a2b3c4d5e63");

    private CapatazAdaptation() {}

    /** Nivel (0-2) del Capataz contra este estilo del jugador. */
    public static int level(Player p, Style s) {
        CompoundTag d = CapatazVoice.data(p);
        int n = d.getInt(s.key);
        if (s != Style.FLIGHT) {
            int all = d.getInt(Style.RANGED.key) + d.getInt(Style.MELEE.key) + d.getInt(Style.EXPLOSIVE.key);
            if (n * 4 < all) {
                return 0;                                                    // no es "su" estilo
            }
        }
        return n >= s.level2 ? 2 : n >= s.level1 ? 1 : 0;
    }

    private static void count(Player p, Style s, int amount) {
        CompoundTag d = CapatazVoice.data(p);
        d.putInt(s.key, d.getInt(s.key) + amount);
        if (level(p, s) > 0) {
            CapatazVoice.observe(p, s.note);
        }
    }

    // ------------------------------------------------------------------ lo que hace el jugador

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void kill(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof Enemy) || !(event.getSource().getEntity() instanceof ServerPlayer p)) {
            return;
        }
        Style s = styleOf(event.getSource(), p);
        if (s != null) {
            count(p, s, 1);
        }
    }

    static Style styleOf(DamageSource src, Player p) {
        if (src.is(DamageTypeTags.IS_EXPLOSION)) {
            return Style.EXPLOSIVE;
        }
        if (src.is(WeaponDamage.BULLET) || src.is(WeaponDamage.ENERGY) || src.is(WeaponDamage.ANTIMATTER) || src.getDirectEntity() instanceof Projectile) {
            return Style.RANGED;
        }
        return src.getDirectEntity() == p ? Style.MELEE : null;
    }

    @SubscribeEvent
    public static void flight(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer sp && sp.tickCount % 20 == 0
                && !sp.isCreative() && !sp.isSpectator()
                && (sp.isFallFlying() || com.bryanamaya.tecnocinetico.gear.GearEvents.THRUSTING.contains(sp.getUUID()))) {
            count(sp, Style.FLIGHT, 1);
        }
    }

    // ------------------------------------------------------------------ lo que hace el Capataz

    public static boolean isLote(Mob m) {
        var key = ForgeRegistries.ENTITY_TYPES.getKey(m.getType());
        return key != null && key.getNamespace().equals(Tecnocinetico.MOD_ID) && key.getPath().startsWith("corrupted");
    }

    @SubscribeEvent
    public static void spawn(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Mob m)
                || !isLote(m) || m.getPersistentData().contains(ADAPTED)) {
            return;
        }
        m.getPersistentData().putBoolean(ADAPTED, true);
        Player p = level.getNearestPlayer(m.getX(), m.getY(), m.getZ(), RANGE, e -> !e.isSpectator() && !((Player) e).isCreative());
        if (p != null) {
            apply(m, p);
        }
    }

    /** Prepara este mob contra el estilo del jugador. */
    public static void apply(Mob m, Player p) {
        CompoundTag tag = m.getPersistentData();
        int ranged = level(p, Style.RANGED), melee = level(p, Style.MELEE), boom = level(p, Style.EXPLOSIVE), fly = level(p, Style.FLIGHT);
        if (ranged > 0) {
            modifier(m, Attributes.ARMOR, ARMOR, ranged * 3.0D);
            tag.putInt("AdaptRanged", ranged);
            if (ranged >= 2 && wears(m) && m.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
                wear(m, EquipmentSlot.HEAD, new ItemStack(ModItems.SCRAP_HELMET.get()));
                wear(m, EquipmentSlot.CHEST, new ItemStack(ModItems.SCRAP_CHESTPLATE.get()));
            }
        }
        if (melee > 0) {
            modifier(m, Attributes.MAX_HEALTH, HEALTH, melee * 4.0D);
            modifier(m, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK, 0.3D * melee);
            m.setHealth(m.getMaxHealth());
            tag.putInt("AdaptMelee", melee);
            if (melee >= 2 && wears(m) && m.getMainHandItem().isEmpty() && m.getAttribute(Attributes.ATTACK_DAMAGE) != null) {
                wear(m, EquipmentSlot.MAINHAND, new ItemStack(ModItems.SCRAP_MACHETE.get()));
            }
        }
        if (boom > 0) {
            tag.putInt("AdaptExplosive", boom);
        }
        if (fly > 0 && m.level() instanceof ServerLevel sl && m.getRandom().nextFloat() < (fly >= 2 ? 0.15F : 0.08F)
                && sl.getEntitiesOfClass(com.bryanamaya.tecnocinetico.entity.custom.DroneEntity.class, p.getBoundingBox().inflate(RANGE)).size() < 3) {
            var drone = ModEntities.DRONE.get().create(sl);
            if (drone != null) {
                drone.moveTo(m.getX(), m.getY() + 6, m.getZ(), m.getYRot(), 0);
                drone.finalizeSpawn(sl, sl.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.REINFORCEMENT, null, null);
                drone.getPersistentData().putBoolean(ADAPTED, true);
                sl.addFreshEntity(drone);
            }
        }
    }

    private static boolean wears(Mob m) {
        return !(m instanceof com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedSkin s) || s.wearsScrap();
    }

    private static void modifier(Mob m, net.minecraft.world.entity.ai.attributes.Attribute attr, UUID id, double amount) {
        var inst = m.getAttribute(attr);
        if (inst != null && inst.getModifier(id) == null) {
            inst.addPermanentModifier(new AttributeModifier(id, "Capataz: adaptación", amount, AttributeModifier.Operation.ADDITION));
        }
    }

    private static void wear(Mob m, EquipmentSlot slot, ItemStack stack) {
        m.setItemSlot(slot, stack);
        m.setDropChance(slot, 0.0F);                                         // no es una fábrica de chatarra gratis
    }

    /** Reducciones de daño de los adaptados. */
    @SubscribeEvent
    public static void hurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Mob m) || !m.getPersistentData().contains(ADAPTED)) {
            return;
        }
        CompoundTag t = m.getPersistentData();
        DamageSource src = event.getSource();
        float f = 1.0F;
        if (src.is(DamageTypeTags.IS_EXPLOSION)) {
            int b = t.getInt("AdaptExplosive");
            f = b >= 2 ? 0.3F : b == 1 ? 0.6F : 1.0F;
        } else if (t.getInt("AdaptRanged") > 0 && (src.is(WeaponDamage.BULLET) || src.is(WeaponDamage.ENERGY) || src.is(WeaponDamage.ANTIMATTER) || src.getDirectEntity() instanceof Projectile)) {
            f = 0.75F;
        } else if (t.getInt("AdaptMelee") > 0 && src.getDirectEntity() instanceof Player) {
            f = 0.8F;
        }
        event.setAmount(event.getAmount() * f);
    }
}
