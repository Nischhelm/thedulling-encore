package net.mcreator.thedulling.patience;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling"
)
public class PatienceHooks {
   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent e) {
      if (e.phase == Phase.END) {
         if (e.player instanceof ServerPlayer sp) {
            if (sp.level() instanceof ServerLevel lvl) {
               long t = lvl.getGameTime();
               if (t % 100L == 0L) {
                  PatienceManager.tick5s(lvl, sp);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onBreak(BreakEvent e) {
      if (e.getPlayer() instanceof ServerPlayer sp) {
         if (e.getLevel() instanceof ServerLevel lvl) {
            PatienceManager.onBreakDullBlock(lvl, sp, e.getState());
         }
      }
   }

   @SubscribeEvent
   public static void onKill(LivingDeathEvent e) {
      if (e.getSource().getEntity() instanceof ServerPlayer sp) {
         if (sp.level() instanceof ServerLevel lvl) {
            if (e.getEntity() != null) {
               PatienceManager.onPlayerKill(lvl, sp, e.getEntity());
            }
         }
      }
   }
}
