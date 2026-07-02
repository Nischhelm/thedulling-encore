package net.mcreator.thedulling.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class VerglasteelUpgradeTemplateItem extends SmithingTemplateItem {
   private static final List<ResourceLocation> BASE_ICONS = List.of(
      ResourceLocation.fromNamespaceAndPath("minecraft", "item/empty_armor_slot_helmet"),
      ResourceLocation.fromNamespaceAndPath("minecraft", "item/empty_armor_slot_chestplate"),
      ResourceLocation.fromNamespaceAndPath("minecraft", "item/empty_armor_slot_leggings"),
      ResourceLocation.fromNamespaceAndPath("minecraft", "item/empty_armor_slot_boots"),
      ResourceLocation.fromNamespaceAndPath("minecraft", "item/empty_slot_sword"),
      ResourceLocation.fromNamespaceAndPath("minecraft", "item/empty_slot_pickaxe"),
      ResourceLocation.fromNamespaceAndPath("minecraft", "item/empty_slot_axe"),
      ResourceLocation.fromNamespaceAndPath("minecraft", "item/empty_slot_shovel"),
      ResourceLocation.fromNamespaceAndPath("minecraft", "item/empty_slot_hoe")
   );
   private static final List<ResourceLocation> ADDITIONAL_ICONS = List.of(ResourceLocation.fromNamespaceAndPath("minecraft", "item/empty_slot_ingot"));
   private static final Component BASE_SLOT_DESC = Component.literal("Add netherite armor, weapon, or tool").withStyle(ChatFormatting.GRAY);
   private static final Component ADDITIONS_SLOT_DESC = Component.literal("Add Verglasteel Ingot").withStyle(ChatFormatting.GRAY);
   private static final Component APPLIES_TO_VALUE = Component.literal("Netherite Equipment").withStyle(ChatFormatting.BLUE);
   private static final Component INGREDIENTS_VALUE = Component.literal("Verglasteel Ingot").withStyle(ChatFormatting.BLUE);
   private static final Component TITLE = Component.literal("Verglasteel Upgrade").withStyle(ChatFormatting.GRAY);

   public VerglasteelUpgradeTemplateItem() {
      super(APPLIES_TO_VALUE, INGREDIENTS_VALUE, TITLE, BASE_SLOT_DESC, ADDITIONS_SLOT_DESC, BASE_ICONS, ADDITIONAL_ICONS);
   }

   public Rarity getRarity(ItemStack stack) {
      return Rarity.UNCOMMON;
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(TITLE);
      tooltip.add(
         Component.literal("Applies to: ").withStyle(ChatFormatting.GRAY).append(Component.literal("Netherite Equipment").withStyle(ChatFormatting.BLUE))
      );
      tooltip.add(
         Component.literal("Ingredients: ").withStyle(ChatFormatting.GRAY).append(Component.literal("Verglasteel Ingot").withStyle(ChatFormatting.BLUE))
      );
   }
}
