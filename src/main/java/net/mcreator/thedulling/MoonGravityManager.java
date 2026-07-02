package net.mcreator.thedulling;

import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;

public final class MoonGravityManager {
   public static final double NORMAL_GRAVITY_SCALE = 1.0;
   public static final double MOON_GRAVITY_SCALE = 0.35;

   private MoonGravityManager() {
   }

   public static boolean hasMoonGravity(Player player) {
      AttributeInstance inst = player.getAttribute((Attribute)ThedullingModAttributes.GRAVITY_SCALE.get());
      return inst != null && inst.getValue() < 0.999;
   }

   public static void setMoonGravity(Player player, boolean enabled) {
      AttributeInstance inst = player.getAttribute((Attribute)ThedullingModAttributes.GRAVITY_SCALE.get());
      if (inst != null) {
         inst.setBaseValue(enabled ? 0.35 : 1.0);
         player.fallDistance = 0.0F;
      }
   }

   public static double getGravityScale(Player player) {
      AttributeInstance inst = player.getAttribute((Attribute)ThedullingModAttributes.GRAVITY_SCALE.get());
      return inst != null ? inst.getValue() : 1.0;
   }
}
