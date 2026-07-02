package net.mcreator.thedulling.client;

import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public class AbyssalFishingRodItemProperties {
   @SubscribeEvent
   public static void onClientSetup(FMLClientSetupEvent event) {
      event.enqueueWork(
         () -> ItemProperties.register(
               (Item)ThedullingModItems.ABYSSAL_FISHING_ROD.get(),
               ResourceLocation.fromNamespaceAndPath("minecraft", "cast"),
               (stack, level, entity, seed) -> {
                  if (entity instanceof Player player) {
                     if (level == null) {
                        return 0.0F;
                     } else if (player.fishing != null && player.fishing.isAlive()) {
                        return 1.0F;
                     } else {
                        AABB box = player.getBoundingBox().inflate(128.0);
                        boolean hasAnyOwnedHook = !level.getEntitiesOfClass(
                              FishingHook.class, box, h -> h != null && h.isAlive() && h.getPlayerOwner() == player
                           )
                           .isEmpty();
                        return hasAnyOwnedHook ? 1.0F : 0.0F;
                     }
                  } else {
                     return 0.0F;
                  }
               }
            )
      );
   }
}
