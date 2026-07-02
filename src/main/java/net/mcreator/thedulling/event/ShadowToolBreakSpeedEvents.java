package net.mcreator.thedulling.event;

import net.mcreator.thedulling.item.CosmicGoldPickaxeItem;
import net.mcreator.thedulling.item.CosmicGoldShovelItem;
import net.mcreator.thedulling.item.SacredPickaxeItem;
import net.mcreator.thedulling.item.SacredShovelItem;
import net.mcreator.thedulling.item.ShadowPickaxeItem;
import net.mcreator.thedulling.item.ShadowShovelItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerEvent.BreakSpeed;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class ShadowToolBreakSpeedEvents {
   private static final int LOW_LIGHT_MAX = 6;

   private ShadowToolBreakSpeedEvents() {
   }

   @SubscribeEvent
   public static void onBreakSpeed(BreakSpeed event) {
      Player player = event.getEntity();
      if (player != null) {
         Level level = player.level();
         ItemStack stack = player.getMainHandItem();
         if (!stack.isEmpty()) {
            Item item = stack.getItem();
            BlockPos pos = player.blockPosition();
            boolean dark = level.getMaxLocalRawBrightness(pos) <= 6;
            boolean deep = pos.getY() < 0;
            float multiplier = 1.0F;
            if (!(item instanceof ShadowPickaxeItem) && !(item instanceof SacredPickaxeItem) && !(item instanceof CosmicGoldPickaxeItem)) {
               if ((item instanceof ShadowShovelItem || item instanceof SacredShovelItem || item instanceof CosmicGoldShovelItem) && dark) {
                  multiplier = 1.5F;
               }
            } else if (dark && deep) {
               multiplier = 2.0F;
            } else if (dark || deep) {
               multiplier = 1.5F;
            }

            if (multiplier > 1.0F) {
               event.setNewSpeed(event.getNewSpeed() * multiplier);
            }
         }
      }
   }
}
