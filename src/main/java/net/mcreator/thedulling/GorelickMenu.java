package net.mcreator.thedulling;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;

public class GorelickMenu extends ChestMenu {
   public static final int CONTAINER_SIZE = 27;
   private static final int ROWS = 3;
   private static final int SLOT_MAINHAND = 0;
   private static final int SLOT_OFFHAND = 1;
   private static final int SLOT_HEAD = 2;
   private static final int SLOT_CHEST = 3;
   private static final int SLOT_LEGS = 4;
   private static final int SLOT_FEET = 5;

   public GorelickMenu(int id, Inventory playerInv, FriendlyByteBuf buf) {
      this(id, playerInv, new SimpleContainer(27));
   }

   public GorelickMenu(int id, Inventory playerInv, Container inv) {
      super((MenuType)ThedullingmodMenus1.GORELICK_MENU.get(), id, playerInv, inv, 3);
      this.setBg(2, InventoryMenu.EMPTY_ARMOR_SLOT_HELMET);
      this.setBg(3, InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE);
      this.setBg(4, InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS);
      this.setBg(5, InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS);
      this.setBg(1, InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD);
      this.setBg(0, InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD);
   }

   private void setBg(int slotIndex, ResourceLocation sprite) {
      Slot s = this.getSlot(slotIndex);
      s.setBackground(InventoryMenu.BLOCK_ATLAS, sprite);
   }
}
