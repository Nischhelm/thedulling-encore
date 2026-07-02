package net.mcreator.thedulling.client;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public final class AdapticonDeathAttackClient {
   private static final List<AdapticonDeathAttackClient.ActiveVisual> ACTIVE = new ArrayList<>();

   private AdapticonDeathAttackClient() {
   }

   public static void start(UUID id, ResourceLocation dimensionId, double x, double y, double z) {
      for (AdapticonDeathAttackClient.ActiveVisual visual : ACTIVE) {
         if (visual.id.equals(id)) {
            return;
         }
      }

      ACTIVE.add(new AdapticonDeathAttackClient.ActiveVisual(id, dimensionId, new Vec3(x, y, z)));
   }

   public static List<AdapticonDeathAttackClient.ActiveVisual> getActive() {
      return ACTIVE;
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Iterator<AdapticonDeathAttackClient.ActiveVisual> it = ACTIVE.iterator();

         while (it.hasNext()) {
            AdapticonDeathAttackClient.ActiveVisual visual = it.next();
            visual.age++;
            if (visual.age > 1460) {
               it.remove();
            }
         }
      }
   }

   @SubscribeEvent
   public static void onClientLogout(LoggingOut event) {
      ACTIVE.clear();
   }

   public static final class ActiveVisual {
      public final UUID id;
      public final ResourceLocation dimensionId;
      public final Vec3 origin;
      public int age = 0;

      public ActiveVisual(UUID id, ResourceLocation dimensionId, Vec3 origin) {
         this.id = id;
         this.dimensionId = dimensionId;
         this.origin = origin;
      }
   }
}
