package net.mcreator.thedulling.util;

import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class ElderwoodWeaponEffects {
   public static boolean isElderwoodWeapon(ItemStack stack) {
      return stack.is((Item)ThedullingModItems.ELDERWOOD_AXE.get()) || stack.is((Item)ThedullingModItems.ELDERWOOD_SWORD.get());
   }

   public static void trySpawnHitXp(ItemStack stack, LivingEntity target, LivingEntity attacker) {
      if (attacker.level() instanceof ServerLevel serverLevel) {
         if (target instanceof Mob) {
            if (isElderwoodWeapon(stack)) {
               if (serverLevel.random.nextFloat() < 0.05F) {
                  int xpAmount = 1 + serverLevel.random.nextInt(2);
                  ExperienceOrb orb = new ExperienceOrb(serverLevel, target.getX(), target.getY() + (double)target.getBbHeight() * 0.5, target.getZ(), xpAmount);
                  serverLevel.addFreshEntity(orb);
               }
            }
         }
      }
   }
}
