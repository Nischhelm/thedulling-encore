package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class AnvilSpecialHandler {
   private static final String TAG_AEC_APPLIED = "AncientEnchantmentCoreApplied";

   @SubscribeEvent
   public static void onAnvilUpdate(AnvilUpdateEvent event) {
      ItemStack left = event.getLeft();
      ItemStack right = event.getRight();
      if (!left.isEmpty() || !right.isEmpty()) {
         ItemStack book = ItemStack.EMPTY;
         ItemStack orb = ItemStack.EMPTY;
         ItemStack core = ItemStack.EMPTY;
         if (left.getItem() instanceof EnchantedBookItem) {
            book = left;
         }

         if (right.getItem() instanceof EnchantedBookItem) {
            book = right;
         }

         if (!left.isEmpty()) {
            if (left.is((Item)ThedullingModItems.ORB_OF_INDECISION.get())) {
               orb = left;
            }

            if (left.is((Item)ThedullingModItems.ANCIENT_ENCHANTMENT_CORE.get())) {
               core = left;
            }
         }

         if (!right.isEmpty()) {
            if (right.is((Item)ThedullingModItems.ORB_OF_INDECISION.get())) {
               orb = right;
            }

            if (right.is((Item)ThedullingModItems.ANCIENT_ENCHANTMENT_CORE.get())) {
               core = right;
            }
         }

         if (!book.isEmpty() && !orb.isEmpty()) {
            handleOrbReroll(event, book);
         } else if (book.isEmpty() || core.isEmpty() || !handleAncientCore(event, book)) {
            handleTurboBookApply(event, left, right);
         }
      }
   }

   private static void handleOrbReroll(AnvilUpdateEvent event, ItemStack bookIn) {
      ListTag enchList = EnchantedBookItem.getEnchantments(bookIn);
      int count = enchList.size();
      if (count > 0) {
         List<Enchantment> pool = new ArrayList<>();

         for (Enchantment e : ForgeRegistries.ENCHANTMENTS.getValues()) {
            if (e != null && e.isDiscoverable()) {
               pool.add(e);
            }
         }

         if (!pool.isEmpty()) {
            RandomSource rng = event.getPlayer() != null ? event.getPlayer().getRandom() : RandomSource.createNewThreadLocalInstance();
            ItemStack out = new ItemStack(Items.ENCHANTED_BOOK);

            for (int i = 0; i < count; i++) {
               CompoundTag tag = enchList.getCompound(i);
               String idStr = tag.getString("id");
               int oldLvl = tag.getShort("lvl");
               Enchantment oldEnch = (Enchantment)ForgeRegistries.ENCHANTMENTS.getValue(ResourceLocation.fromNamespaceAndPath(idStr));
               if (oldEnch != null) {
                  Enchantment newEnch;
                  if (pool.size() == 1) {
                     newEnch = pool.get(0);
                  } else {
                     newEnch = null;

                     for (int attempts = 0; attempts < 5; attempts++) {
                        Enchantment pick = pool.get(rng.nextInt(pool.size()));
                        if (pick != oldEnch) {
                           newEnch = pick;
                           break;
                        }

                        newEnch = pick;
                     }
                  }

                  if (newEnch != null) {
                     int newLvl = Mth.clamp(oldLvl, 1, newEnch.getMaxLevel());
                     EnchantedBookItem.addEnchantment(out, new EnchantmentInstance(newEnch, newLvl));
                  }
               }
            }

            if (!out.isEmpty()) {
               int levelCost = 5 + 2 * count;
               event.setOutput(out);
               event.setCost(levelCost);
               event.setMaterialCost(1);
            }
         }
      }
   }

   private static boolean handleAncientCore(AnvilUpdateEvent event, ItemStack bookIn) {
      CompoundTag tag = bookIn.getTag();
      if (tag != null && tag.getBoolean("AncientEnchantmentCoreApplied")) {
         return false;
      } else {
         Map<Enchantment, Integer> enchants = EnchantmentHelper.getEnchantments(bookIn);
         boolean changed = false;

         for (Entry<Enchantment, Integer> entry : enchants.entrySet()) {
            Enchantment ench = entry.getKey();
            int level = entry.getValue();
            if (level == ench.getMaxLevel()) {
               entry.setValue(level + 1);
               changed = true;
            }
         }

         if (!changed) {
            return false;
         } else {
            ItemStack result = new ItemStack(Items.ENCHANTED_BOOK);
            EnchantmentHelper.setEnchantments(enchants, result);
            result.getOrCreateTag().putBoolean("AncientEnchantmentCoreApplied", true);
            event.setOutput(result);
            event.setCost(30);
            event.setMaterialCost(1);
            return true;
         }
      }
   }

   private static void handleTurboBookApply(AnvilUpdateEvent event, ItemStack left, ItemStack right) {
      ItemStack turboBook = ItemStack.EMPTY;
      ItemStack target = ItemStack.EMPTY;
      if (left.getItem() instanceof EnchantedBookItem && isTurboBook(left)) {
         turboBook = left;
         target = right;
      } else if (right.getItem() instanceof EnchantedBookItem && isTurboBook(right)) {
         turboBook = right;
         target = left;
      }

      if (!turboBook.isEmpty() && !target.isEmpty()) {
         if (!target.is((Item)ThedullingModItems.ORB_OF_INDECISION.get()) && !target.is((Item)ThedullingModItems.ANCIENT_ENCHANTMENT_CORE.get())) {
            if (target.isEnchantable() || target.isEnchanted()) {
               Map<Enchantment, Integer> bookEnchs = EnchantmentHelper.getEnchantments(turboBook);
               if (!bookEnchs.isEmpty()) {
                  boolean hasOverMax = false;

                  for (Entry<Enchantment, Integer> e : bookEnchs.entrySet()) {
                     Enchantment ench = e.getKey();
                     int lvl = e.getValue();
                     if (ench != null && lvl > ench.getMaxLevel()) {
                        hasOverMax = true;
                        break;
                     }
                  }

                  if (hasOverMax) {
                     ItemStack out = target.copy();
                     Map<Enchantment, Integer> targetEnchs = EnchantmentHelper.getEnchantments(out);

                     for (Entry<Enchantment, Integer> ex : bookEnchs.entrySet()) {
                        Enchantment ench = ex.getKey();
                        int lvl = ex.getValue();
                        if (ench != null && ench.canEnchant(out)) {
                           int current = targetEnchs.getOrDefault(ench, 0);
                           int merged = Math.max(current, lvl);
                           targetEnchs.put(ench, merged);
                        }
                     }

                     if (!targetEnchs.isEmpty()) {
                        EnchantmentHelper.setEnchantments(targetEnchs, out);
                        int cost = 5 + 3 * bookEnchs.size();
                        event.setOutput(out);
                        event.setCost(cost);
                        event.setMaterialCost(1);
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean isTurboBook(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      return tag != null && tag.getBoolean("AncientEnchantmentCoreApplied");
   }
}
