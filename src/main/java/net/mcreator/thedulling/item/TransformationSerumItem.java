package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

public class TransformationSerumItem extends Item {
   public TransformationSerumItem() {
      super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
   }

   @OnlyIn(Dist.CLIENT)
   public boolean isFoil(ItemStack itemstack) {
      return true;
   }

   public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
      if (!(target instanceof Villager)) {
         return InteractionResult.PASS;
      } else {
         Level level = target.level();
         if (!level.isClientSide) {
            target.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.TRANSFORMATION.get(), 20, 0, false, false, false));
            if (!player.getAbilities().instabuild) {
               stack.shrink(1);
            }
         }

         return InteractionResult.sidedSuccess(level.isClientSide);
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.transformation_serum.description_0"));
   }
}
