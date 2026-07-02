package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraftforge.registries.ForgeRegistries;

public final class GorelickMerchantTrades {
   public static final int TRUST_TO_TRADE = 100;
   public static final int TRUST_RARE = 400;
   public static final int COMMON_MAX_USES = 9;
   public static final int RARE_MAX_USES = 3;

   private GorelickMerchantTrades() {
   }

   public static List<GorelickMerchantTrades.TradeFactory> COMMON() {
      List<GorelickMerchantTrades.TradeFactory> list = new ArrayList<>();
      list.add(r -> offer(new ItemStack(Items.BONE, 4), ItemStack.EMPTY, new ItemStack(Items.STICK, 2), 9));
      list.add(r -> offer(new ItemStack(Items.RAW_COPPER, 16), new ItemStack(Items.COAL, 12), new ItemStack(Items.COPPER_INGOT, 16), 9));
      list.add(r -> offer(new ItemStack(Items.RAW_IRON, 16), new ItemStack(Items.COAL, 12), new ItemStack(Items.IRON_INGOT, 16), 9));
      list.add(r -> offer(new ItemStack(Items.LAPIS_LAZULI, 16), ItemStack.EMPTY, mod("BASIC_CORE", 1), 9));
      list.add(r -> offer(new ItemStack(Items.LAPIS_LAZULI, 12), ItemStack.EMPTY, mod("REMAINS", 9), 9));
      list.add(r -> offer(new ItemStack(Items.LAPIS_LAZULI, 64), ItemStack.EMPTY, randomEnchantedDiamondTool(r), 9));
      list.add(r -> offer(new ItemStack(Items.LAPIS_LAZULI, 64), ItemStack.EMPTY, randomEnchantedDiamondArmor(r), 9));
      list.add(r -> offer(new ItemStack(Items.LAPIS_LAZULI, 24), ItemStack.EMPTY, new ItemStack(Items.GOLDEN_APPLE, 1), 9));
      list.add(r -> offer(new ItemStack(Items.LAPIS_LAZULI, 24), ItemStack.EMPTY, new ItemStack(Items.MILK_BUCKET, 1), 9));
      list.add(r -> offer(new ItemStack(Items.LAPIS_LAZULI, 32), ItemStack.EMPTY, new ItemStack(Items.BLUE_ICE, 4), 9));
      list.add(r -> offer(new ItemStack(Items.LAPIS_LAZULI, 64), ItemStack.EMPTY, mod("BLACK_ICE_SHARD", 1), 9));
      list.add(r -> offer(new ItemStack(Items.LAVA_BUCKET, 1), ItemStack.EMPTY, new ItemStack(Items.OBSIDIAN, 10), 9));
      return list;
   }

   public static List<GorelickMerchantTrades.TradeFactory> RARE() {
      List<GorelickMerchantTrades.TradeFactory> list = new ArrayList<>();
      list.add(r -> offer(new ItemStack(Items.LAPIS_LAZULI, 64), ItemStack.EMPTY, mod("VERGLASTEEL_UPGRADE_TEMPLATE", 1), 3));
      list.add(r -> offer(new ItemStack(Items.LAPIS_LAZULI, 64), ItemStack.EMPTY, mod("VERGLASITE", 1), 3));
      list.add(r -> offer(new ItemStack(Items.LAPIS_LAZULI, 64), ItemStack.EMPTY, new ItemStack(Items.ANCIENT_DEBRIS, 1), 3));
      list.add(r -> offer(new ItemStack(Items.DIAMOND, 5), ItemStack.EMPTY, mod("CATALYST", 3), 3));
      list.add(r -> offer(mod("RAW_THORIUM", 16), ItemStack.EMPTY, mod("RADIANT_ALLOY", 4), 3));
      list.add(r -> offer(mod("BASIC_CORE", 4), ItemStack.EMPTY, mod("NODE_CORE", 1), 3));
      list.add(r -> offer(mod("WIDOWS_WEEPING", 1), ItemStack.EMPTY, mod("MEMORY", 2), 3));
      return list;
   }

   private static MerchantOffer offer(ItemStack buyA, ItemStack buyB, ItemStack sell, int maxUses) {
      if (sell == null || sell.isEmpty()) {
         return null;
      } else if (buyA != null && !buyA.isEmpty()) {
         if (buyB == null) {
            buyB = ItemStack.EMPTY;
         }

         return new MerchantOffer(buyA, buyB, sell, maxUses, 0, 0.0F);
      } else {
         return null;
      }
   }

   private static ItemStack mod(String registryNameMaybeCaps, int count) {
      String path = registryNameMaybeCaps.toLowerCase(Locale.ROOT);
      Item item = (Item)ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", path));
      return item != null && item != Items.AIR ? new ItemStack(item, count) : ItemStack.EMPTY;
   }

   private static ItemStack randomEnchantedDiamondTool(RandomSource r) {
      Item[] tools = new Item[]{Items.DIAMOND_SWORD, Items.DIAMOND_PICKAXE, Items.DIAMOND_AXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_HOE};
      ItemStack stack = new ItemStack(tools[r.nextInt(tools.length)], 1);
      return EnchantmentHelper.enchantItem(r, stack, 20, false);
   }

   private static ItemStack randomEnchantedDiamondArmor(RandomSource r) {
      Item[] armor = new Item[]{Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS};
      ItemStack stack = new ItemStack(armor[r.nextInt(armor.length)], 1);
      return EnchantmentHelper.enchantItem(r, stack, 24, false);
   }

   @FunctionalInterface
   public interface TradeFactory {
      MerchantOffer create(RandomSource var1);
   }
}
