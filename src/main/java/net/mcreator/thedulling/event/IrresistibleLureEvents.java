package net.mcreator.thedulling.event;

import net.mcreator.thedulling.enchantment.FishingAncientHooks;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class IrresistibleLureEvents {
   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Player player = event.player;
         if (!player.level().isClientSide()) {
            if (player.isAlive()) {
               if (player.tickCount % 10 == 0) {
                  ItemStack rod = FishingAncientHooks.getHeldIrresistibleLureRod(player);
                  if (!rod.isEmpty()) {
                     for (Mob mob : player.level()
                        .getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(16.0, 8.0, 16.0), FishingAncientHooks::isAttractedAquatic)) {
                        double distSqr = mob.distanceToSqr(player);
                        mob.getLookControl().setLookAt(player, 30.0F, 30.0F);
                        if (distSqr <= 6.25) {
                           mob.getNavigation().stop();
                        } else {
                           mob.getNavigation().moveTo(player, mob.isInWaterOrBubble() ? 1.2 : 1.0);
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
