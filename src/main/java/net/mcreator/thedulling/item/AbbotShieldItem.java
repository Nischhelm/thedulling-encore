package net.mcreator.thedulling.item;

import java.util.List;
import java.util.function.Consumer;
import net.mcreator.thedulling.client.renderer.AbbotShieldBEWLR;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public class AbbotShieldItem extends ShieldItem {
   public AbbotShieldItem() {
      super(new Properties().durability(672).rarity(Rarity.UNCOMMON));
   }

   public int getEnchantmentValue() {
      return 4;
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.abbot_shield.description_0"));
   }

   public void initializeClient(Consumer<IClientItemExtensions> consumer) {
      consumer.accept(new IClientItemExtensions() {
         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            return AbbotShieldBEWLR.INSTANCE;
         }
      });
   }
}
