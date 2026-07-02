package net.mcreator.thedulling.system;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   bus = Bus.FORGE
)
public final class AnvilCurseHooks {
   @SubscribeEvent
   public static void onFallingPlaces(EntityPlaceEvent e) {
      Entity ent = e.getEntity();
      if (ent instanceof FallingBlockEntity) {
         if (ent.getPersistentData().getBoolean("thedulling_anvilcurse_fb")) {
            e.setCanceled(true);
            if (!ent.level().isClientSide && ent.level() instanceof ServerLevel sl) {
               sl.sendParticles(ParticleTypes.SMOKE, ent.getX(), ent.getY(), ent.getZ(), 8, 0.2, 0.2, 0.2, 0.01);
            }

            ent.discard();
         }
      }
   }
}
