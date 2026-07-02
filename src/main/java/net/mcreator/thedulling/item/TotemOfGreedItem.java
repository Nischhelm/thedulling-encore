package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.Clone;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

public class TotemOfGreedItem extends Item {
   public TotemOfGreedItem() {
      super(new Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.totem_of_greed.description_0"));
   }

   @EventBusSubscriber(
      modid = "thedulling"
   )
   public static class GreedTotemEvents {
      private static final String KEY_USED = "TD_GreedTotemUsed";
      private static final String KEY_INV = "TD_GreedTotemInv";

      @SubscribeEvent
      public static void onDeath(LivingDeathEvent event) {
         if (event.getEntity() instanceof ServerPlayer player) {
            Level level = player.level();
            if (!level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
               ItemStack off = player.getOffhandItem();
               if (off.is((Item)ThedullingModItems.TOTEM_OF_GREED.get())) {
                  off.shrink(1);
                  CompoundTag bag = saveInventory(player.getInventory());
                  player.getPersistentData().putBoolean("TD_GreedTotemUsed", true);
                  player.getPersistentData().put("TD_GreedTotemInv", bag);
               }
            }
         }
      }

      @SubscribeEvent
      public static void onLivingDrops(LivingDropsEvent event) {
         if (event.getEntity() instanceof ServerPlayer player) {
            if (player.getPersistentData().getBoolean("TD_GreedTotemUsed")) {
               event.getDrops().clear();
            }
         }
      }

      @SubscribeEvent
      public static void onClone(Clone event) {
         if (event.isWasDeath()) {
            Player original = event.getOriginal();
            Player respawned = event.getEntity();
            CompoundTag data = original.getPersistentData();
            if (data.getBoolean("TD_GreedTotemUsed")) {
               if (data.contains("TD_GreedTotemInv", 10)) {
                  CompoundTag bag = data.getCompound("TD_GreedTotemInv");
                  restoreInventory(respawned.getInventory(), bag);
               }

               respawned.getPersistentData().remove("TD_GreedTotemUsed");
               respawned.getPersistentData().remove("TD_GreedTotemInv");
            }
         }
      }

      private static CompoundTag saveInventory(Inventory inv) {
         CompoundTag root = new CompoundTag();
         ListTag items = new ListTag();

         for (int i = 0; i < inv.items.size(); i++) {
            ItemStack st = (ItemStack)inv.items.get(i);
            CompoundTag t = new CompoundTag();
            t.putByte("Slot", (byte)i);
            if (!st.isEmpty()) {
               st.save(t);
            }

            items.add(t);
         }

         root.put("Items", items);
         ListTag armor = new ListTag();

         for (int i = 0; i < inv.armor.size(); i++) {
            ItemStack st = (ItemStack)inv.armor.get(i);
            CompoundTag t = new CompoundTag();
            t.putByte("Slot", (byte)i);
            if (!st.isEmpty()) {
               st.save(t);
            }

            armor.add(t);
         }

         root.put("Armor", armor);
         ListTag offhand = new ListTag();

         for (int i = 0; i < inv.offhand.size(); i++) {
            ItemStack st = (ItemStack)inv.offhand.get(i);
            CompoundTag t = new CompoundTag();
            t.putByte("Slot", (byte)i);
            if (!st.isEmpty()) {
               st.save(t);
            }

            offhand.add(t);
         }

         root.put("Offhand", offhand);
         return root;
      }

      private static void restoreInventory(Inventory inv, CompoundTag root) {
         for (int i = 0; i < inv.items.size(); i++) {
            inv.items.set(i, ItemStack.EMPTY);
         }

         for (int i = 0; i < inv.armor.size(); i++) {
            inv.armor.set(i, ItemStack.EMPTY);
         }

         for (int i = 0; i < inv.offhand.size(); i++) {
            inv.offhand.set(i, ItemStack.EMPTY);
         }

         ListTag items = root.getList("Items", 10);

         for (int i = 0; i < items.size(); i++) {
            CompoundTag t = items.getCompound(i);
            int slot = t.getByte("Slot") & 255;
            ItemStack st = ItemStack.of(t);
            if (slot >= 0 && slot < inv.items.size()) {
               inv.items.set(slot, st);
            }
         }

         ListTag armor = root.getList("Armor", 10);

         for (int ix = 0; ix < armor.size(); ix++) {
            CompoundTag t = armor.getCompound(ix);
            int slot = t.getByte("Slot") & 255;
            ItemStack st = ItemStack.of(t);
            if (slot >= 0 && slot < inv.armor.size()) {
               inv.armor.set(slot, st);
            }
         }

         ListTag offhand = root.getList("Offhand", 10);

         for (int ixx = 0; ixx < offhand.size(); ixx++) {
            CompoundTag t = offhand.getCompound(ixx);
            int slot = t.getByte("Slot") & 255;
            ItemStack st = ItemStack.of(t);
            if (slot >= 0 && slot < inv.offhand.size()) {
               inv.offhand.set(slot, st);
            }
         }
      }
   }
}
