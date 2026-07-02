package net.mcreator.thedulling;

import net.mcreator.thedulling.client.EnchantedClientState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.EntityEvent.Size;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public class EnchantedSizeClient {
   private static final String NBT_CLIENT_SEEN = "thedulling_enchanted_client_seen";

   @SubscribeEvent
   public static void onEntitySize(Size event) {
      if (event.getEntity() instanceof LivingEntity le) {
         if (EnchantedClientState.isEnchanted(le.getId())) {
            event.setNewSize(event.getNewSize().scale(1.2F));
            event.setNewEyeHeight(event.getNewEyeHeight() * 1.2F);
         }
      }
   }

   @SubscribeEvent
   public static void onClientLivingTick(LivingTickEvent event) {
      LivingEntity e = event.getEntity();
      if (e.level().isClientSide) {
         boolean enchanted = EnchantedClientState.isEnchanted(e.getId());
         boolean seen = e.getPersistentData().getBoolean("thedulling_enchanted_client_seen");
         if (enchanted != seen) {
            e.getPersistentData().putBoolean("thedulling_enchanted_client_seen", enchanted);
            e.refreshDimensions();
         }
      }
   }
}
