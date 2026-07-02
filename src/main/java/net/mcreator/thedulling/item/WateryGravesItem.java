package net.mcreator.thedulling.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.RecordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

public class WateryGravesItem extends RecordItem {
   private static final int COMPARATOR_OUTPUT = 13;
   private static final int LENGTH_SECONDS = 180;

   public WateryGravesItem() {
      super(
         13,
         (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "waterygraves")),
         new Properties().stacksTo(1).rarity(Rarity.RARE),
         180
      );
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.watery_graves.description_0"));
      list.add(Component.literal("Laura Shigihara").withStyle(ChatFormatting.GRAY));
   }
}
