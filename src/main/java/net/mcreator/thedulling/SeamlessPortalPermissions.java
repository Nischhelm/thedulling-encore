package net.mcreator.thedulling;

import java.lang.reflect.Field;
import net.mcreator.thedulling.entity.MissionaryEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;

public final class SeamlessPortalPermissions {
   private SeamlessPortalPermissions() {
   }

   public static boolean canUsePortals(Entity entity) {
      if (entity == null) {
         return false;
      } else {
         try {
            Field field = entity.getClass().getField("CanUsePortals");
            if (field.getType() == boolean.class) {
               return field.getBoolean(entity);
            } else if (field.getType() != Boolean.class) {
               return true;
            } else {
               Boolean value = (Boolean)field.get(entity);
               return value == null || value;
            }
         } catch (NoSuchFieldException var3) {
            return true;
         } catch (IllegalAccessException var4) {
            return true;
         }
      }
   }

   public static boolean canUsePrivatePortal(Entity entity) {
      return entity instanceof ServerPlayer || entity instanceof Projectile || entity instanceof MissionaryEntity;
   }
}
