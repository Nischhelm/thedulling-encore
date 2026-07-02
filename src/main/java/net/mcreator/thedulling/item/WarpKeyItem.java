package net.mcreator.thedulling.item;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

public class WarpKeyItem extends Item {
   private static final int MAX_RANGE = 16;
   private static final int COOLDOWN_TICKS = 100;

   public WarpKeyItem() {
      super(new Properties().stacksTo(1).rarity(Rarity.EPIC));
   }

   @OnlyIn(Dist.CLIENT)
   public boolean isFoil(ItemStack itemstack) {
      return true;
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.literal("§7Sneak + Right-click to blink; Right-click to open Ender Chest"));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (!level.isClientSide) {
         ServerPlayer sp = (ServerPlayer)player;
         if (sp.isShiftKeyDown()) {
            boolean ok = tryBlink(sp);
            if (ok) {
               sp.getCooldowns().addCooldown(this, 100);
               return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }

            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
         }

         MenuProvider prov = new SimpleMenuProvider(
            (id, inv, p) -> ChestMenu.threeRows(id, inv, p.getEnderChestInventory()), Component.translatable("container.enderchest")
         );
         sp.openMenu(prov);
         level.playSound(null, sp.blockPosition(), SoundEvents.ENDER_CHEST_OPEN, SoundSource.PLAYERS, 0.8F, 1.0F);
      }

      return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
   }

   public static boolean tryBlink(ServerPlayer sp) {
      ItemStack held = sp.getMainHandItem();
      if (!(held.getItem() instanceof WarpKeyItem)) {
         return false;
      } else if (sp.getCooldowns().isOnCooldown(held.getItem())) {
         return false;
      } else {
         ServerLevel sl = sp.serverLevel();
         Vec3 eye = sp.getEyePosition();
         Vec3 look = sp.getLookAngle();
         Vec3 end = eye.add(look.scale(16.0));
         BlockHitResult bhr = sl.clip(new ClipContext(eye, end, Block.COLLIDER, Fluid.NONE, sp));
         Vec3 target = bhr.getType() == Type.MISS ? end : bhr.getLocation().add(look.scale(-0.25));
         Vec3 best = findFurthestSafePosition(sl, sp, target, eye);
         if (best == null) {
            return false;
         } else {
            float yaw = sp.getYRot();
            float pitch = sp.getXRot();
            sl.playSound(null, sp.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
            sp.teleportTo(sl, best.x, best.y, best.z, yaw, pitch);
            sp.resetFallDistance();
            sl.playSound(null, sp.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
            return true;
         }
      }
   }

   private static Vec3 findFurthestSafePosition(ServerLevel sl, ServerPlayer sp, Vec3 target, Vec3 startEye) {
      Vec3 dir = target.subtract(startEye);
      double dist = dir.length();
      if (dist < 0.001) {
         return null;
      } else {
         dir = dir.scale(1.0 / dist);

         for (double d = Math.min(16.0, dist); d >= 0.5; d -= 0.5) {
            Vec3 pos = startEye.add(dir.scale(d));
            Vec3 feet = new Vec3(pos.x, Math.floor(pos.y - 1.0) + 1.0, pos.z);
            if (isAreaSafe(sl, feet, sp)) {
               return feet;
            }

            Vec3 feetUp = feet.add(0.0, 1.0, 0.0);
            if (isAreaSafe(sl, feetUp, sp)) {
               return feetUp;
            }
         }

         return null;
      }
   }

   private static boolean isAreaSafe(ServerLevel sl, Vec3 feet, ServerPlayer sp) {
      AABB box = sp.getDimensions(sp.getPose()).makeBoundingBox(feet.x, feet.y, feet.z);
      return sl.noCollision(box);
   }
}
