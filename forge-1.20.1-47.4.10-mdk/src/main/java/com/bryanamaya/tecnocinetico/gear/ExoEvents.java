package com.bryanamaya.tecnocinetico.gear;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.ModItems;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Efectos de los módulos del exoesqueleto (servidor y cliente: la velocidad de picar se calcula en los dos, con el
 * equipo sincronizado).
 * <ul>
 *   <li>Servos de Fuerza (brazos): con una herramienta de picar/talar/cavar en la mano y un bloque que le corresponde,
 *       pica un {@link #SERVO_SPEED} más rápido. Gasta {@link #SERVO_FE} FE por bloque roto.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class ExoEvents {

    public static final float SERVO_SPEED = 0.4F;
    public static final int SERVO_FE = 10;

    private ExoEvents() {}

    /** ¿Los servos ayudan con este bloque y esta herramienta (y hay batería)? */
    public static boolean servosHelp(Player p, BlockState state) {
        if (p.isSpectator()) {
            return false;
        }
        ItemStack tool = p.getMainHandItem();
        if (!(tool.getItem() instanceof DiggerItem) || !tool.isCorrectToolForDrops(state) && tool.getDestroySpeed(state) <= 1.0F) {
            return false;
        }
        if (!state.is(BlockTags.MINEABLE_WITH_PICKAXE) && !state.is(BlockTags.MINEABLE_WITH_AXE) && !state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
            return false;
        }
        return TacticalGear.of(p).map(g -> g.active(p, TacticalGear.ARMS).is(ModItems.POWER_SERVOS.get())
                && g.energy() >= SERVO_FE).orElse(false);
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (servosHelp(event.getEntity(), event.getState())) {
            event.setNewSpeed(event.getNewSpeed() * (1 + SERVO_SPEED));
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        Player p = event.getPlayer();
        if (!p.isCreative() && servosHelp(p, event.getState())) {
            TacticalGear.of(p).ifPresent(g -> g.drain(SERVO_FE));
        }
    }
}
