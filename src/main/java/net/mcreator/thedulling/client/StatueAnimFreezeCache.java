package net.mcreator.thedulling.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class StatueAnimFreezeCache {
   private static final Map<Integer, StatueAnimFreezeCache.FrozenAnim> MAP = new HashMap<>();

   private StatueAnimFreezeCache() {
   }

   public static StatueAnimFreezeCache.FrozenAnim get(int id) {
      return MAP.get(id);
   }

   public static void put(int id, StatueAnimFreezeCache.FrozenAnim f) {
      MAP.put(id, f);
   }

   public static void remove(int id) {
      MAP.remove(id);
   }

   public static void clear() {
      MAP.clear();
   }

   public static final class FrozenAnim {
      public final float limbSwing;
      public final float limbSwingAmount;
      public final float ageInTicks;
      public final float netHeadYaw;
      public final float headPitch;

      public FrozenAnim(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
         this.limbSwing = limbSwing;
         this.limbSwingAmount = limbSwingAmount;
         this.ageInTicks = ageInTicks;
         this.netHeadYaw = netHeadYaw;
         this.headPitch = headPitch;
      }
   }
}
