package net.mcreator.thedulling.init;

import net.minecraft.world.level.ItemLike;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.MOD
)
public final class ThedullingCreativeTabFiller {
   private ThedullingCreativeTabFiller() {
   }

   @SubscribeEvent
   public static void onBuildTab(BuildCreativeModeTabContentsEvent event) {
      if (event.getTab() == ThedullingModTabs.DULLING.get()) {
         event.accept((ItemLike)ThedullingModBlocks.SWARDCREEP.get());
         event.accept((ItemLike)ThedullingModItems.ABBOT_SHIELD.get());
      }
   }
}
