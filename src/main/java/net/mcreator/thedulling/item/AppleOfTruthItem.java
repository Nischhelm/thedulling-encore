package net.mcreator.thedulling.item;

import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties.Builder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

public class AppleOfTruthItem extends Item {
   private static final ResourceKey<Level> YVXZLIGHT_DIM = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("thedulling", "yvxzlight"));

   public AppleOfTruthItem() {
      super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC).food(new Builder().nutrition(10).saturationMod(1.0F).alwaysEat().build()));
   }

   @OnlyIn(Dist.CLIENT)
   public boolean isFoil(ItemStack stack) {
      return true;
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
      super.appendHoverText(stack, level, lines, flag);
      lines.add(Component.translatable("item.thedulling.apple_of_truth.description_0"));
   }

   public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
      ItemStack result = super.finishUsingItem(stack, level, entity);
      if (!level.isClientSide && entity instanceof ServerPlayer sp) {
         ServerLevel target = sp.server.getLevel(YVXZLIGHT_DIM);
         if (target != null) {
            double x = sp.getX();
            double z = sp.getZ();
            float yaw = sp.getYRot();
            float pitch = sp.getXRot();
            sp.teleportTo(target, x, 100.0, z, yaw, pitch);
         }
      }

      return result;
   }
}
