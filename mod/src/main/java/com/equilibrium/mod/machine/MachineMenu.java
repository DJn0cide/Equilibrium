package com.equilibrium.mod.machine;

import com.equilibrium.mod.player.Milestones;
import com.equilibrium.mod.water.Water;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The screen's server side, for both machines. */
public final class MachineMenu extends AbstractContainerMenu {
    private static final int ROW = 9, INVENTORY = 27;

    public final Machine machine;
    private final Container container;
    private final ContainerData data;

    /** On the client: filled by the server. */
    MachineMenu(Machine machine, int id, Inventory inv) { this(machine, id, inv, new SimpleContainer(machine.slots()), new SimpleContainerData(machine.data())); }

    MachineMenu(Machine machine, int id, Inventory inv, Container container, ContainerData data) {
        super(ModBlocks.menu(machine), id);
        this.machine = machine;
        this.container = container;
        this.data = data;
        for (int i = 0; i < machine.slots(); i++) addSlot(new MachineSlot(i));
        for (int i = 0; i < INVENTORY; i++) addSlot(new Slot(inv, ROW + i, 8 + 18 * (i % ROW), 84 + 18 * (i / ROW)));
        for (int i = 0; i < ROW; i++) addSlot(new Slot(inv, i, 8 + 18 * i, 142));
        addDataSlots(data);
    }

    private final class MachineSlot extends Slot {
        MachineSlot(int i) { super(MachineMenu.this.container, i, machine.x(i), machine.y(i)); }

        @Override public boolean mayPlace(ItemStack s) { return machine.accepts(getContainerSlot(), s); }

        /** Water that is done teaches the next step. */
        @Override public void onTake(Player p, ItemStack s) {
            super.onTake(p, s);
            if (getContainerSlot() == 0 && p instanceof ServerPlayer sp && Water.isContainer(s) && Water.quality(s) == machine.makes())
                Milestones.reach(sp, machine == Machine.BOILER ? "boiled" : "filtered");
        }

        @Override public int getMaxStackSize() { return getContainerSlot() == 0 ? 1 : super.getMaxStackSize(); }
    }

    /** See {@link Machine} for what the numbers are. */
    public int data(int i) { return data.get(i); }

    @Override public boolean stillValid(Player p) { return container.stillValid(p); }

    @Override public ItemStack quickMoveStack(Player p, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack s = slot.getItem(), before = s.copy();
        int own = machine.slots(), hotbar = own + INVENTORY, end = hotbar + ROW;
        boolean moved;
        if (index < own) moved = moveItemStackTo(s, own, end, true);
        else moved = moveItemStackTo(s, 0, own, false) || (index < hotbar ? moveItemStackTo(s, hotbar, end, false) : moveItemStackTo(s, own, hotbar, false));
        if (!moved) return ItemStack.EMPTY;
        if (s.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (s.getCount() == before.getCount()) return ItemStack.EMPTY;
        slot.onTake(p, before);
        return before;
    }
}
