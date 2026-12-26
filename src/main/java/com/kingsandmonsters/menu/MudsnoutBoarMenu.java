package com.kingsandmonsters.menu;

import com.kingsandmonsters.ModItems;
import com.kingsandmonsters.ModMenus;
import com.kingsandmonsters.entity.MudsnoutBoar;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The horse screen with a saddle slot and, under it, one for trotter shoes. */
public class MudsnoutBoarMenu extends AbstractContainerMenu {
    private static final int BOAR_SLOTS = 2;

    private final Container gear;
    private final MudsnoutBoar boar;

    public MudsnoutBoarMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(containerId, inventory, findBoar(inventory, buffer.readVarInt()));
    }

    public MudsnoutBoarMenu(int containerId, Inventory inventory, MudsnoutBoar boar) {
        super(ModMenus.MUDSNOUT_BOAR.get(), containerId);
        this.boar = boar;
        this.gear = boar == null ? new SimpleContainer(BOAR_SLOTS) : boar.getGear();
        gear.startOpen(inventory.player);

        addSlot(new Slot(gear, MudsnoutBoar.SADDLE_SLOT, 8, 18) {
            @Override
            public void set(ItemStack stack) {
                boolean equipping = !hasItem() && stack.is(Items.SADDLE);
                boolean removing = hasItem() && stack.isEmpty();
                super.set(stack);
                if ((equipping || removing) && boar != null) {
                    boar.playSaddleEquipSound();
                }
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.SADDLE) && !hasItem();
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        addSlot(new Slot(gear, MudsnoutBoar.SHOE_SLOT, 8, 36) {
            @Override
            public void set(ItemStack stack) {
                boolean equipping = !hasItem() && stack.is(ModItems.IRON_TROTTER_SHOES.get());
                super.set(stack);
                if (equipping && boar != null) {
                    boar.playShoeEquipSound();
                }
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModItems.IRON_TROTTER_SHOES.get()) && !hasItem();
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 142));
        }
    }

    private static MudsnoutBoar findBoar(Inventory inventory, int entityId) {
        return inventory.player.level().getEntity(entityId) instanceof MudsnoutBoar boar ? boar : null;
    }

    public MudsnoutBoar getBoar() {
        return boar;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack original = slot.getItem();
        ItemStack copy = original.copy();

        if (index < BOAR_SLOTS) {
            if (!moveItemStackTo(original, BOAR_SLOTS, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(original, 0, BOAR_SLOTS, false)) {
            // Everything else has nowhere to go but the inventory and hotbar.
            return ItemStack.EMPTY;
        }
        if (original.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        gear.stopOpen(player);
    }

    @Override
    public boolean stillValid(Player player) {
        return boar == null
                || boar.isAlive() && !boar.isRemoved() && boar.distanceToSqr(player) < 64.0 || boar.hasPassenger(player);
    }
}
