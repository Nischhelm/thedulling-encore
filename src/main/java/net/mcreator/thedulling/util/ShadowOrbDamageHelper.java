package net.mcreator.thedulling.util;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.ThrownExperienceBottle;
import net.minecraft.world.entity.projectile.ThrownPotion;

public final class ShadowOrbDamageHelper {
   private ShadowOrbDamageHelper() {
   }

   public static float resolveDamage(Projectile projectile) {
      if (projectile instanceof IShadowOrbDamageProvider provider) {
         return Math.max(0.0F, provider.getShadowOrbCaptureDamage());
      } else if (projectile instanceof AbstractArrow arrow) {
         return Math.max(1.0F, (float)arrow.getBaseDamage());
      } else if (projectile instanceof AbstractHurtingProjectile) {
         return 4.0F;
      } else if (projectile instanceof ShulkerBullet) {
         return 4.0F;
      } else if (projectile instanceof FireworkRocketEntity) {
         return 4.0F;
      } else if (projectile instanceof ThrownPotion) {
         return 1.0F;
      } else if (projectile instanceof Snowball) {
         return 1.0F;
      } else if (projectile instanceof ThrownExperienceBottle) {
         return 1.0F;
      } else if (projectile instanceof ThrownEnderpearl) {
         return 1.0F;
      } else if (projectile instanceof FishingHook) {
         return 1.0F;
      } else {
         float speed = (float)projectile.getDeltaMovement().length();
         return Mth.clamp(speed * 2.5F, 1.0F, 4.0F);
      }
   }
}
