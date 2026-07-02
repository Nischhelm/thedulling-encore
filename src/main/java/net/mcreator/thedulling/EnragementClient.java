package net.mcreator.thedulling;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

public class EnragementClient {
   private static final Map<Integer, EnragementClient.ClientEnragedState> ENRAGED = new HashMap<>();

   public static void set(int entityId, boolean enraged, long untilGameTime) {
      if (!enraged) {
         ENRAGED.remove(entityId);
      } else {
         ENRAGED.put(entityId, new EnragementClient.ClientEnragedState(untilGameTime));
      }
   }

   public static boolean isEnraged(Entity entity) {
      if (entity == null) {
         return false;
      } else {
         EnragementClient.ClientEnragedState state = ENRAGED.get(entity.getId());
         if (state == null) {
            return false;
         } else {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level == null) {
               return false;
            } else if (state.untilGameTime > 0L && minecraft.level.getGameTime() > state.untilGameTime) {
               ENRAGED.remove(entity.getId());
               return false;
            } else {
               return true;
            }
         }
      }
   }

   public static int countLoadedEnragedEntities() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level == null) {
         return 0;
      } else {
         int count = 0;
         cleanup();

         for (Integer entityId : ENRAGED.keySet()) {
            Entity entity = minecraft.level.getEntity(entityId);
            if (entity != null && !entity.isRemoved()) {
               count++;
            }
         }

         return count;
      }
   }

   public static void cleanup() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level == null) {
         ENRAGED.clear();
      } else {
         long gameTime = minecraft.level.getGameTime();
         Iterator<Entry<Integer, EnragementClient.ClientEnragedState>> iterator = ENRAGED.entrySet().iterator();

         while (iterator.hasNext()) {
            Entry<Integer, EnragementClient.ClientEnragedState> entry = iterator.next();
            EnragementClient.ClientEnragedState state = entry.getValue();
            Entity entity = minecraft.level.getEntity(entry.getKey());
            if (entity == null || entity.isRemoved()) {
               iterator.remove();
            } else if (state.untilGameTime > 0L && gameTime > state.untilGameTime) {
               iterator.remove();
            }
         }
      }
   }

   private static record ClientEnragedState(long untilGameTime) {
   }
}
