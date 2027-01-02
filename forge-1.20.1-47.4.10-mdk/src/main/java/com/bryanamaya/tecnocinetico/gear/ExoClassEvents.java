package com.bryanamaya.tecnocinetico.gear;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/**
 * Bonos de clase del exoesqueleto ({@link ExoClass}): atributos (armadura, velocidad, empuje, vida, alcance) puestos
 * en el tick del jugador en el servidor, daño de flechas, arco que tensa antes y picado más rápido. Los golpes del
 * Combatiente están en {@link ExoMeleeEvents}.
 * Los de las armas de fuego (recarga, retroceso, dispersión, freno) los aplican las propias armas.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class ExoClassEvents {

    private static final UUID ARMOR = UUID.fromString("0b6d3f1e-2a51-4c7e-9f3b-5e7a1d2c4b01");
    private static final UUID ATTACK_SPEED = UUID.fromString("0b6d3f1e-2a51-4c7e-9f3b-5e7a1d2c4b08");
    private static final UUID ATTACK_REACH = UUID.fromString("0b6d3f1e-2a51-4c7e-9f3b-5e7a1d2c4b09");
    private static final UUID HEALTH = UUID.fromString("0b6d3f1e-2a51-4c7e-9f3b-5e7a1d2c4b03");
    private static final UUID SPEED = UUID.fromString("0b6d3f1e-2a51-4c7e-9f3b-5e7a1d2c4b04");
    private static final UUID KNOCKBACK = UUID.fromString("0b6d3f1e-2a51-4c7e-9f3b-5e7a1d2c4b05");
    private static final UUID REACH = UUID.fromString("0b6d3f1e-2a51-4c7e-9f3b-5e7a1d2c4b06");
    private static final UUID SWIM = UUID.fromString("0b6d3f1e-2a51-4c7e-9f3b-5e7a1d2c4b07");

    private ExoClassEvents() {}

    // ------------------------------------------------------------------ atributos

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player p = event.player;
        if (event.phase != TickEvent.Phase.END || p.level().isClientSide || p.tickCount % 10 != 0) {
            return;
        }
        apply(p);
    }

    /** Pone los atributos de la clase del marco (servidor) y gasta el mantenimiento. */
    public static void apply(Player p) {
        ItemStack frame = p.isSpectator() ? ItemStack.EMPTY : ExoClass.frame(p);
        ExoClass worn = ExoFrameItem.classOf(frame);
        int shooter = ExoClass.SHOOTER.tier(p), melee = ExoClass.MELEE.tier(p);
        boolean pioneer = ExoClass.PIONEER.tier(p) > 0;

        set(p, Attributes.ARMOR, ARMOR, "Exoesqueleto", worn == null ? 0 : worn.armor(frame), AttributeModifier.Operation.ADDITION);
        set(p, Attributes.MAX_HEALTH, HEALTH, "Exoesqueleto", worn == null ? 0 : worn.health(frame), AttributeModifier.Operation.ADDITION);
        set(p, Attributes.MOVEMENT_SPEED, SPEED, "Exoesqueleto", (shooter > 0 ? ExoClass.speed(frame) : 0) + (pioneer ? ExoClass.run(frame) : 0)
                + (ExoTree.has(p, ExoTree.Node.LEGS) ? .10 : 0), AttributeModifier.Operation.MULTIPLY_BASE);
        set(p, ForgeMod.SWIM_SPEED.get(), SWIM, "Exoesqueleto", pioneer ? ExoClass.swim(frame) : 0, AttributeModifier.Operation.MULTIPLY_BASE);
        set(p, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK, "Exoesqueleto", ExoMeleeEvents.unstoppable(p) ? 1 : ExoTree.has(p, ExoTree.Node.FOOTING) ? .8 : 0,
                AttributeModifier.Operation.ADDITION);
        set(p, Attributes.ATTACK_SPEED, ATTACK_SPEED, "Exoesqueleto", (ExoTree.has(p, ExoTree.Node.PISTONS) ? .15 : 0) + (ExoMeleeEvents.fury(p) ? .50 : 0),
                AttributeModifier.Operation.MULTIPLY_BASE);
        set(p, ForgeMod.ENTITY_REACH.get(), ATTACK_REACH, "Exoesqueleto", ExoTree.has(p, ExoTree.Node.FOOTING) ? .5 : 0, AttributeModifier.Operation.ADDITION);
        set(p, ForgeMod.BLOCK_REACH.get(), REACH, "Exoesqueleto", (pioneer ? ExoClass.reach(frame) : 0)
                + (TacticalGear.hasModule(p, com.bryanamaya.tecnocinetico.item.ModItems.MAGNETIC_ARM) ? 1.5 : 0), AttributeModifier.Operation.ADDITION);
        if (p.getHealth() > p.getMaxHealth()) {
            p.setHealth(p.getMaxHealth());                                         // se quitó el marco con vida extra
        }
        if (p.tickCount % 20 == 0 && shooter + melee > 0 || p.tickCount % 20 == 0 && pioneer) {
            ExoClass.use(p, ExoClass.IDLE_FE);                                     // mantener el exoesqueleto en marcha
        }
    }

    /** Pone, cambia o quita un modificador transitorio (0 = quitarlo). */
    private static void set(Player p, Attribute attr, UUID id, String name, double amount, AttributeModifier.Operation op) {
        AttributeInstance inst = p.getAttribute(attr);
        if (inst == null) {
            return;
        }
        AttributeModifier cur = inst.getModifier(id);
        if (cur != null && cur.getAmount() == amount) {
            return;
        }
        if (cur != null) {
            inst.removeModifier(id);
        }
        if (amount != 0) {
            inst.addTransientModifier(new AttributeModifier(id, name, amount, op));
        }
    }

    // ------------------------------------------------------------------ Pionero: caídas, fuego y arco

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        DamageSource src = event.getSource();
        if (event.getEntity() instanceof Player victim) {                         // Pionero: caídas y fuego
            int e = ExoClass.PIONEER.tier(victim);
            if (e > 0 && src.is(net.minecraft.tags.DamageTypeTags.IS_FALL)) {
                event.setAmount(event.getAmount() * (1 - ExoClass.fall(ExoClass.frame(victim))));
                ExoClass.use(victim, ExoClass.USE_FE);
            } else if (e > 0 && src.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) {
                event.setAmount(event.getAmount() * (1 - ExoClass.fire(ExoClass.frame(victim))));
                ExoClass.use(victim, 1);
            }
        }
        if (!(src.getEntity() instanceof Player p) || event.getEntity() == p) {
            return;
        }
        int t = ExoClass.PIONEER.tier(p);
        if (t > 0 && src.getDirectEntity() instanceof AbstractArrow) {
            event.setAmount(event.getAmount() * (1 + ExoClass.bow(ExoClass.frame(p))));
            ExoClass.use(p, ExoClass.USE_FE);
        }
    }

    /** El arco y la ballesta tensan antes: de cada 10 ticks, el Pionero gana uno, o tres con Arquería (en los dos lados igual). */
    @SubscribeEvent
    public static void onUseTick(LivingEntityUseItemEvent.Tick event) {
        if (!(event.getEntity() instanceof Player p) || !(event.getItem().getItem() instanceof BowItem || event.getItem().getItem() instanceof CrossbowItem)) {
            return;
        }
        int t = ExoClass.PIONEER.tier(p);
        if (t > 0 && event.getDuration() > 1 && event.getDuration() % 10 < (ExoTree.has(p, ExoTree.Node.ARCHERY) ? 3 : 1)) {
            event.setDuration(event.getDuration() - 1);
        }
    }

    /** Pionero: salta más alto (el salto lo calcula el cliente del propio jugador; el servidor lo acepta). */
    @SubscribeEvent
    public static void onJump(net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof Player p) {
            int t = ExoClass.PIONEER.tier(p);
            if (t > 0) {
                p.setDeltaMovement(p.getDeltaMovement().add(0, ExoClass.jump(ExoClass.frame(p)), 0));
            }
        }
    }

    // ------------------------------------------------------------------ Pionero: picar más rápido

    /** ¿El Pionero pica este bloque más rápido? Herramienta de picar/talar/cavar adecuada para el bloque. */
    private static boolean pioneerHelps(Player p, BlockState state) {
        ItemStack tool = p.getMainHandItem();
        return tool.getItem() instanceof DiggerItem && (tool.isCorrectToolForDrops(state) || tool.getDestroySpeed(state) > 1.0F)
                && (state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_AXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL));
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        int t = ExoClass.PIONEER.tier(event.getEntity());
        if (t > 0 && pioneerHelps(event.getEntity(), event.getState())) {
            event.setNewSpeed(event.getNewSpeed() * (1 + ExoClass.mining(ExoClass.frame(event.getEntity()))));
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        Player p = event.getPlayer();
        if (ExoClass.PIONEER.tier(p) > 0 && pioneerHelps(p, event.getState())) {
            ExoClass.use(p, ExoClass.USE_FE);
        }
    }
}
