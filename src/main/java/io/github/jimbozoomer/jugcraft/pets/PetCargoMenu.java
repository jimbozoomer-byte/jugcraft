package io.github.jimbozoomer.jugcraft.pets;

import net.minecraft.world.Container;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;

/** Same vanilla chest screen and storage checks, with an explicit server-side owner for recall. */
public class PetCargoMenu extends ChestMenu {
    final Mob mount;

    public PetCargoMenu(int id, Inventory player, Container cargo, int rows, Mob mount) {
        super(rows == 3 ? MenuType.GENERIC_9x3 : MenuType.GENERIC_9x1, id, player, cargo, rows);
        this.mount = mount;
    }
}
