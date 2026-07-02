package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public class AbyssalFishingRodItem extends FishingRodItem {
   public static final String ABYSSAL_HOOK_TAG = "thedulling_abyssal_hook";

   public AbyssalFishingRodItem() {
      super(new Properties().durability(192));
   }

   public boolean isValidRepairItem(ItemStack itemstack, ItemStack repairitem) {
      return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.GAZE_ROD.get())}).test(repairitem);
   }

   public int getEnchantmentValue() {
      return 18;
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.abyssal_fishing_rod.description_0"));
   }

   private static List<FishingHook> getActiveAbyssalHooks(Level level, Player player) {
      AABB box = player.getBoundingBox().inflate(128.0);
      return level.getEntitiesOfClass(
         FishingHook.class, box, h -> h != null && h.isAlive() && h.getPlayerOwner() == player && h.getTags().contains("thedulling_abyssal_hook")
      );
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      List<FishingHook> hooks = getActiveAbyssalHooks(level, player);
      if (!hooks.isEmpty()) {
         if (!level.isClientSide) {
            int totalDamage = 0;

            for (FishingHook hook : List.copyOf(hooks)) {
               if (hook != null && hook.isAlive()) {
                  totalDamage += hook.retrieve(stack);
                  if (hook.isAlive()) {
                     hook.discard();
                  }
               }
            }

            if (player.fishing != null) {
               player.fishing = null;
            }

            if (totalDamage > 0) {
               stack.hurtAndBreak(totalDamage, player, p -> p.broadcastBreakEvent(hand));
            }
         }

         level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.NEUTRAL, 1.0F, 1.0F);
         player.awardStat(Stats.ITEM_USED.get(this));
         return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
      } else {
         level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.NEUTRAL, 0.5F, 0.9F);
         player.awardStat(Stats.ITEM_USED.get(this));
         if (!level.isClientSide) {
            int luck = EnchantmentHelper.getFishingLuckBonus(stack);
            int speed = EnchantmentHelper.getFishingSpeedBonus(stack);
            float[] yawOffsets = new float[]{-10.0F, 0.0F, 10.0F};

            for (float yawOff : yawOffsets) {
               FishingHook hookx = new FishingHook(player, level, luck, speed);
               hookx.addTag("thedulling_abyssal_hook");
               player.fishing = hookx;
               hookx.shootFromRotation(player, player.getXRot(), player.getYRot() + yawOff, 0.0F, 1.5F, 1.0F);
               level.addFreshEntity(hookx);
            }
         }

         return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
      }
   }
}
