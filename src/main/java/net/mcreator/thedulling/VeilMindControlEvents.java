package net.mcreator.thedulling;

import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling"
)
public final class VeilMindControlEvents {
   private VeilMindControlEvents() {
   }

   @SubscribeEvent
   public static void onLivingTick(LivingTickEvent event) {
      if (!event.getEntity().level().isClientSide) {
         if (event.getEntity() instanceof Mob mob) {
            long var6 = mob.level().getGameTime();
            boolean underControl = mob.getPersistentData().getLong("dulling_veil_until") > var6;
            boolean locked = mob.getPersistentData().getLong("dulling_veil_lock_until") > var6;
            if (underControl || locked) {
               VeilMindControl.tickVeiledHost(mob);
            }
         }
      }
   }
}
