package com.bryanamaya.tecnocinetico.menu;

import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.SlotItemHandler;

/**
 * Ranura de un inventario de máquina/equipo que avisa al inventario cuando el menú cambia su pila "por dentro"
 * (shift-clic que junta o separa una pila: Minecraft hace grow/shrink y llama a setChanged, que en SlotItemHandler no
 * llega a onContentsChanged). Sin esto la máquina no se marca como modificada y, al recargar el chunk, vuelve la
 * cantidad vieja (duplicado o pérdida).
 */
public class SavingSlot extends SlotItemHandler {

    public SavingSlot(IItemHandler handler, int index, int x, int y) {
        super(handler, index, x, y);
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (getItemHandler() instanceof IItemHandlerModifiable m) {
            m.setStackInSlot(getSlotIndex(), getItem());                         // misma pila: solo dispara onContentsChanged
        }
    }
}
