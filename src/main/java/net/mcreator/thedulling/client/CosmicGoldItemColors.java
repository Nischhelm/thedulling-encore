package net.mcreator.thedulling.client;

import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent.Item;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public final class CosmicGoldItemColors {
   private CosmicGoldItemColors() {
   }

   @SubscribeEvent
   public static void registerItemColors(Item event) {
      event.register(
         (stack, tintIndex) -> {
            if (tintIndex == 0) {
               return -1;
            } else if (tintIndex >= 1 && tintIndex <= 3) {
               float time = getTime();
               float itemPhase = getItemPhase(stack.getItem());
               switch (tintIndex) {
                  case 1:
                     return animatedPrismColor(time, itemPhase + 0.58F, 175, 0.55F, 0.95F, 0.025F);
                  case 2:
                     return animatedPrismColor(time, itemPhase + 0.7F, 115, 0.48F, 1.0F, 0.018F);
                  case 3:
                     return animatedPrismColor(time, itemPhase + 0.82F, 75, 0.35F, 1.0F, 0.012F);
                  default:
                     return -1;
               }
            } else {
               return -1;
            }
         },
         new ItemLike[]{
            (ItemLike)ThedullingModItems.COSMIC_GOLD_INGOT.get(),
            (ItemLike)ThedullingModItems.COSMIC_GOLD_SWORD.get(),
            (ItemLike)ThedullingModItems.COSMIC_GOLD_AXE.get(),
            (ItemLike)ThedullingModItems.COSMIC_GOLD_PICKAXE.get(),
            (ItemLike)ThedullingModItems.COSMIC_GOLD_SHOVEL.get(),
            (ItemLike)ThedullingModItems.COSMIC_GOLD_HOE.get(),
            (ItemLike)ThedullingModItems.ROD_OF_ULTIMATE_POWER.get()
         }
      );
   }

   private static float getTime() {
      Minecraft mc = Minecraft.getInstance();
      return mc.level != null ? (float)mc.level.getGameTime() + mc.getFrameTime() : (float)(System.currentTimeMillis() % 100000L) / 50.0F;
   }

   private static float getItemPhase(net.minecraft.world.item.Item item) {
      if (item == ThedullingModItems.COSMIC_GOLD_INGOT.get()) {
         return 0.03F;
      } else if (item == ThedullingModItems.COSMIC_GOLD_SWORD.get()) {
         return 0.11F;
      } else if (item == ThedullingModItems.COSMIC_GOLD_AXE.get()) {
         return 0.21F;
      } else if (item == ThedullingModItems.COSMIC_GOLD_PICKAXE.get()) {
         return 0.37F;
      } else if (item == ThedullingModItems.COSMIC_GOLD_SHOVEL.get()) {
         return 0.53F;
      } else if (item == ThedullingModItems.COSMIC_GOLD_HOE.get()) {
         return 0.69F;
      } else {
         return item == ThedullingModItems.ROD_OF_ULTIMATE_POWER.get() ? 0.87F : 0.0F;
      }
   }

   private static int animatedPrismColor(float time, float phase, int alpha, float saturation, float valueBase, float speed) {
      float hue = (time * speed + phase) % 1.0F;
      float pulse = 0.84F + 0.16F * (0.5F + 0.5F * Mth.sin(time * 0.12F + phase * (float) (Math.PI * 2)));
      float value = Mth.clamp(valueBase * pulse, 0.0F, 1.0F);
      int rgb = Mth.hsvToRgb(hue, saturation, value);
      return alpha << 24 | rgb & 16777215;
   }
}
