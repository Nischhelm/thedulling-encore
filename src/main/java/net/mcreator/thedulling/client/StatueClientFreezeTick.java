package net.mcreator.thedulling.client;

import java.util.Iterator;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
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
public class StatueClientFreezeTick {
   @SubscribeEvent
   public static void onClientTick(ClientTickEvent e) {
      if (e.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            Iterator<Entry<Integer, StatueClientState.Info>> it = StatueClientState.entrySet().iterator();

            while (it.hasNext()) {
               Entry<Integer, StatueClientState.Info> entry = it.next();
               int id = entry.getKey();
               StatueClientState.Info info = entry.getValue();
               if (mc.level.getEntity(id) instanceof LivingEntity le) {
                  le.setDeltaMovement(Vec3.ZERO);
                  le.fallDistance = 0.0F;
                  le.setNoGravity(true);
                  le.setYRot(info.yaw);
                  le.setXRot(info.pitch);
                  le.yRotO = info.yaw;
                  le.xRotO = info.pitch;
                  le.setYHeadRot(info.headYaw);
                  le.yHeadRotO = info.headYaw;
                  le.yBodyRot = info.bodyYaw;
                  le.yBodyRotO = info.bodyYaw;
               } else {
                  it.remove();
               }
            }
         }
      }
   }
}
