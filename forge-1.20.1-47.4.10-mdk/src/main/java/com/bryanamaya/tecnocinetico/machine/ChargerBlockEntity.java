package com.bryanamaya.tecnocinetico.machine;

import com.bryanamaya.tecnocinetico.gear.GadgetItem;
import com.bryanamaya.tecnocinetico.gear.ExoFrameItem;
import com.bryanamaya.tecnocinetico.gear.TacticalGear;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Cargador de células: rellena con electricidad lo que se gasta.
 * - Célula de Impulso vacía -> llena (8.000 FE).
 * - Gadgets del Equipo Táctico (visor, propulsor, jetpack, impulsor de esquiva): 20 FE por punto de batería.
 * - Cualquier objeto con batería FE (baterías de otros mods).
 * Cuando el objeto está lleno pasa solo a la salida.
 * - Exoesqueleto puesto: al usar el Cargador (clic derecho) el jugador queda conectado y su marco se carga mientras siga
 *   cerca, aunque cierre la interfaz. Se desconecta al llenarse, alejarse, quitárselo o quedarse el Cargador sin energía.
 */
public class ChargerBlockEntity extends ElectricMachineBlockEntity {

    public static final int CELL_TICKS = 80, CELL_PER_TICK = 100;
    public static final int GADGET_FE_PER_POINT = 20, GADGET_POINTS_PER_TICK = 4;
    public static final int ITEM_FE_PER_TICK = 2_000;

    /** Exo puesto: 500 FE/t de media, a pasos (cada paso reenvía el equipo al cliente). Más lento que dentro del Cargador. */
    public static final int WORN_STEP = 4, WORN_FE_PER_STEP = 2_000;
    public static final double WORN_RANGE = 4.0;

    /** Jugadores conectados a este Cargador (no se guarda: al recargar el mundo se vuelve a usar). */
    private final Set<UUID> wearers = new HashSet<>();

    public ChargerBlockEntity(BlockPos pos, BlockState state) {
        super(MachineBlockEntities.CHARGER.get(), MachineKind.CHARGER, pos, state);
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        return stack.is(ModItems.EMPTY_PULSE_CELL.get()) || stack.getItem() instanceof GadgetItem && !(stack.getItem() instanceof com.bryanamaya.tecnocinetico.gear.BlinkThrusterItem)
                || stack.getMaxStackSize() == 1                                  // una pila de baterías compartiría la carga: 1 paga, todas se llenan
                && stack.getCapability(ForgeCapabilities.ENERGY).map(IEnergyStorage::canReceive).orElse(false);
    }

    @Override
    public void onUsed(Player player) {
        TacticalGear.of(player).ifPresent(g -> {
            if (g.get(TacticalGear.FRAME).getItem() instanceof ExoFrameItem && g.energy() < ExoFrameItem.capacity(g.get(TacticalGear.FRAME))) {
                wearers.add(player.getUUID());
            }
        });
    }

    /** Un paso de carga del exo puesto. Devuelve si el jugador sigue conectado. */
    public boolean chargeWorn(Player player) {
        TacticalGear g = TacticalGear.of(player).orElse(null);
        if (g == null || !player.isAlive() || !(g.get(TacticalGear.FRAME).getItem() instanceof ExoFrameItem)) {
            return false;
        }
        int capacity = ExoFrameItem.capacity(g.get(TacticalGear.FRAME));
        if (player.distanceToSqr(worldPosition.getCenter()) > WORN_RANGE * WORN_RANGE) {
            player.displayClientMessage(Component.translatable("message.tecnocinetico.exo_charge_far"), true);
            return false;
        }
        if (g.energy() < capacity) {
            int in = g.charge(Math.min(WORN_FE_PER_STEP, energy.getEnergyStored()));
            if (in <= 0) {
                player.displayClientMessage(Component.translatable("message.tecnocinetico.exo_charge_no_power"), true);
                return false;
            }
            energy.drain(in);
        }
        if (g.energy() >= capacity) {
            player.displayClientMessage(Component.translatable("message.tecnocinetico.exo_charge_full"), true);
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.3F, 2.0F);
            return false;
        }
        player.displayClientMessage(Component.translatable("message.tecnocinetico.exo_charging", (int) (100L * g.energy() / capacity)), true);
        return true;
    }

    private void chargeWearers() {
        long time = level.getGameTime();
        if (wearers.isEmpty() || time % WORN_STEP != 0) {
            return;
        }
        wearers.removeIf(id -> {
            Player p = level.getPlayerByUUID(id);                                 // null: se fue o cambió de dimensión
            if (p == null || !chargeWorn(p)) {
                return true;
            }
            if (level instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1.1, p.getZ(), 3, 0.3, 0.35, 0.3, 0.05);
            }
            return false;
        });
        if (!wearers.isEmpty() && input(0).isEmpty()) {
            loop(ModSounds.MACHINE_CHARGER.get(), time, 44);                      // con un objeto dentro ya suena él
        }
    }

    @Override
    protected boolean work() {
        chargeWearers();
        ItemStack in = input(0);
        if (in.isEmpty()) {
            return false;
        }
        // Célula de impulso: trabajo de duración fija
        if (in.is(ModItems.EMPTY_PULSE_CELL.get())) {
            ItemStack full = new ItemStack(ModItems.PULSE_CELL.get());
            if (!fits(0, full)) {
                return false;
            }
            if (advance(CELL_TICKS, CELL_PER_TICK)) {
                items.extractItem(0, 1, false);
                output(0, full);
                level.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.3F, 2.0F);
            }
            return true;
        }
        if (!fits(0, in)) {
            return false;
        }
        // Gadget: su batería es el daño del objeto
        if (in.getItem() instanceof GadgetItem) {
            maxProgress = in.getMaxDamage();
            usage = GADGET_FE_PER_POINT * GADGET_POINTS_PER_TICK;
            if (in.getDamageValue() > 0) {
                int points = Math.min(GADGET_POINTS_PER_TICK, in.getDamageValue());
                points = Math.min(points, energy.getEnergyStored() / GADGET_FE_PER_POINT);
                if (points <= 0) {
                    return true;                                          // sin energía: espera
                }
                energy.drain(points * GADGET_FE_PER_POINT);
                ItemStack copy = in.copy();
                copy.setDamageValue(in.getDamageValue() - points);
                items.setStackInSlot(0, copy);
                progress = copy.getMaxDamage() - copy.getDamageValue();
                return true;
            }
            finish(in);
            return true;
        }
        // Objeto con batería FE
        IEnergyStorage cell = in.getCapability(ForgeCapabilities.ENERGY).orElse(null);
        if (cell != null) {
            if (in.getCount() > 1) {
                return false;
            }
            maxProgress = 1000;                                                   // en milésimas: ContainerData es de 16 bits
            usage = ITEM_FE_PER_TICK;
            int want = cell.receiveEnergy(Math.min(ITEM_FE_PER_TICK, energy.getEnergyStored()), true);
            if (want > 0) {
                energy.drain(cell.receiveEnergy(want, false));
                progress = (int) (1000L * cell.getEnergyStored() / Math.max(1, cell.getMaxEnergyStored()));
                setChanged();
                return true;
            }
            if (cell.getEnergyStored() >= cell.getMaxEnergyStored()) {
                finish(in);
            }
            return true;
        }
        return false;
    }

    private void finish(ItemStack in) {
        output(0, in.copy());
        items.setStackInSlot(0, ItemStack.EMPTY);
        progress = 0;
        level.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.3F, 2.0F);
    }

    @Override
    protected void effects(net.minecraft.server.level.ServerLevel level, long time) {
        loop(ModSounds.MACHINE_CHARGER.get(), time, 44);
        if (time % 3 == 0) {
            var p = worldPosition.getCenter();
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, p.x, p.y + 0.55, p.z, 2, 0.25, 0.05, 0.25, 0.05);
        }
    }
}
