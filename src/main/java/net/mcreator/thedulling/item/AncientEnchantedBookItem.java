package net.mcreator.thedulling.item;

import java.util.List;
import java.util.Map;
import net.mcreator.thedulling.AncientEnchantmentDescriptions;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

public class AncientEnchantedBookItem extends Item {
   public AncientEnchantedBookItem() {
      super(new Properties().stacksTo(1).rarity(Rarity.EPIC));
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
      super.appendHoverText(stack, level, tooltip, flag);
      Component line = Component.literal("").withStyle(ChatFormatting.GOLD);
      Map<Enchantment, Integer> enchants = EnchantmentHelper.getEnchantments(stack);

      for (Enchantment e : enchants.keySet()) {
         Component candidate = AncientEnchantmentDescriptions.get(e);
         if (!candidate.getString().isEmpty()) {
            line = candidate;
            break;
         }
      }

      tooltip.add(line);
   }

   @OnlyIn(Dist.CLIENT)
   public boolean isFoil(ItemStack itemstack) {
      return true;
   }
}
