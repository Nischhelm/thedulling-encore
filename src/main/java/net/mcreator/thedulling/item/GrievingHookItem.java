package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.GrievingHookEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class GrievingHookItem extends Item {
   public GrievingHookItem() {
      super(new Properties().durability(64).rarity(Rarity.UNCOMMON));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.grieving_hook.description_0"));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      player.startUsingItem(hand);
      if (!level.isClientSide) {
         GrievingHookEntity existing = findOwnedHook(level, player);
         if (existing == null) {
            if (!player.isCreative() && !hasAmmo(player)) {
               player.stopUsingItem();
               player.displayClientMessage(Component.literal("Grieving Rope or Grieving Loom needed."), true);
               return InteractionResultHolder.fail(stack);
            }

            GrievingHookEntity hook = new GrievingHookEntity((EntityType<? extends GrievingHookEntity>)ThedullingModEntities.GRIEVING_HOOK.get(), level);
            Vec3 origin = player.position().add(0.0, (double)player.getBbHeight() * 0.5, 0.0).add(player.getLookAngle().scale(0.35));
            Vec3 dir = player.getLookAngle();
            hook.moveTo(origin.x, origin.y, origin.z, player.getYRot(), player.getXRot());
            hook.initFromShooter(player, hand, dir, 2.2);
            level.addFreshEntity(hook);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F, 1.5F);
         }
      }

      return InteractionResultHolder.consume(stack);
   }

   public int getUseDuration(ItemStack stack) {
      return 72000;
   }

   public UseAnim getUseAnimation(ItemStack stack) {
      return UseAnim.NONE;
   }

   public void releaseUsing(ItemStack stack, Level level, LivingEntity entityLiving, int timeLeft) {
      if (!level.isClientSide) {
         if (entityLiving instanceof Player player) {
            GrievingHookEntity existing = findOwnedHook(level, player);
            if (existing != null) {
               existing.retractNow(false);
            }
         }
      }
   }

   private static boolean hasAmmo(Player player) {
      Item ropeItem = (Item)ThedullingModItems.GRIEVING_ROPE.get();
      Item loomItem = (Item)ThedullingModItems.GRIEVING_LOOM.get();

      for (ItemStack s : player.getInventory().items) {
         if (!s.isEmpty() && (s.is(ropeItem) || s.is(loomItem))) {
            return true;
         }
      }

      for (ItemStack sx : player.getInventory().offhand) {
         if (!sx.isEmpty() && (sx.is(ropeItem) || sx.is(loomItem))) {
            return true;
         }
      }

      return false;
   }

   private static GrievingHookEntity findOwnedHook(Level level, Player player) {
      AABB box = player.getBoundingBox().inflate(256.0);
      List<GrievingHookEntity> hooks = level.getEntitiesOfClass(GrievingHookEntity.class, box, h -> h.isOwnedBy(player));
      return hooks.isEmpty() ? null : hooks.get(0);
   }
}
