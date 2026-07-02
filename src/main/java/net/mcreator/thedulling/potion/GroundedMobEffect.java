package net.mcreator.thedulling.potion;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class GroundedMobEffect extends MobEffect {
   public GroundedMobEffect() {
      super(MobEffectCategory.NEUTRAL, 3355443);
   }

   public List<ItemStack> getCurativeItems() {
      return new ArrayList<>();
   }

   public boolean isDurationEffectTick(int duration, int amplifier) {
      return true;
   }

   public void applyEffectTick(LivingEntity entity, int amplifier) {
      entity.setNoGravity(false);
      if (entity.isFallFlying() && entity instanceof Player p) {
         p.stopFallFlying();
      }

      boolean isFlyingMob = false;
      if (entity instanceof Mob mob) {
         isFlyingMob = mob.getMoveControl() instanceof FlyingMoveControl || mob.getNavigation() instanceof FlyingPathNavigation;
      }

      if (isFlyingMob) {
         Vec3 v = entity.getDeltaMovement();
         double extraDown = 0.1 + 0.05 * (double)Math.max(0, amplifier);
         double newY = v.y;
         if (newY > -0.15) {
            newY = -0.15 - extraDown;
         } else {
            newY -= extraDown * 0.25;
         }

         double hxzDampen = 0.6;
         entity.setDeltaMovement(v.x * hxzDampen, newY, v.z * hxzDampen);
         entity.hurtMarked = true;
      }
   }
}
