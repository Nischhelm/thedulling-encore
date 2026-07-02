package net.mcreator.thedulling.client;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class StatueClientState {
   private static final Map<Integer, StatueClientState.Info> STATUES = new HashMap<>();

   private StatueClientState() {
   }

   public static boolean isStatue(int entityId) {
      return STATUES.containsKey(entityId);
   }

   public static StatueClientState.Info get(int entityId) {
      return STATUES.get(entityId);
   }

   public static void set(int entityId, boolean statue, float yaw, float pitch, float headYaw, float bodyYaw) {
      if (!statue) {
         STATUES.remove(entityId);
      } else {
         STATUES.put(entityId, new StatueClientState.Info(yaw, pitch, headYaw, bodyYaw));
      }
   }

   public static Set<Entry<Integer, StatueClientState.Info>> entrySet() {
      return STATUES.entrySet();
   }

   public static final class Info {
      public final float yaw;
      public final float pitch;
      public final float headYaw;
      public final float bodyYaw;

      public Info(float yaw, float pitch, float headYaw, float bodyYaw) {
         this.yaw = yaw;
         this.pitch = pitch;
         this.headYaw = headYaw;
         this.bodyYaw = bodyYaw;
      }
   }
}
