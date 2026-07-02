package net.mcreator.thedulling.client;

import java.util.List;
import net.mcreator.thedulling.GrievingHookEntity;
import net.mcreator.thedulling.item.GrievingHookItem;
import net.mcreator.thedulling.network.GrievingHookNet;
import net.mcreator.thedulling.network.GrievingHookSwingPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public class GrievingHookSwingClient {
   private static boolean lastSent = false;
   private static int keepAlive = 0;

   @SubscribeEvent
   public static void clientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer player = mc.player;
         Level level = mc.level;
         if (player != null && level != null) {
            boolean usingHook = player.isUsingItem() && player.getUseItem().getItem() instanceof GrievingHookItem;
            if (usingHook) {
               GrievingHookEntity hook = findOwnedHook(level, player);
               if (hook != null && hook.isLatchedToBlock()) {
                  boolean swingHeld = mc.options.keyAttack.isDown();
                  GrievingHookNet.CHANNEL.sendToServer(new GrievingHookSwingPacket(hook.getId(), swingHeld));
               }
            }
         }
      }
   }

   private static GrievingHookEntity findOwnedHook(Level level, Player player) {
      AABB box = player.getBoundingBox().inflate(256.0);
      List<GrievingHookEntity> hooks = level.getEntitiesOfClass(GrievingHookEntity.class, box, h -> h.isOwnedBy(player));
      return hooks.isEmpty() ? null : hooks.get(0);
   }
}
