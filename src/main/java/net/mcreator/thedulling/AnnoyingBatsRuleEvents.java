package net.mcreator.thedulling;

import net.mcreator.thedulling.init.ThedullingModGameRules;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber
public class AnnoyingBatsRuleEvents {
   @SubscribeEvent
   public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
      Entity entity = event.getEntity();
      if (entity != null) {
         if (entity.getType() == EntityType.BAT) {
            Level level = event.getLevel();
            if (level != null && !level.isClientSide()) {
               if (level.getGameRules().getBoolean(ThedullingModGameRules.ANNOYING_BATS_RULE)) {
                  event.setCanceled(true);
                  entity.discard();
               }
            }
         }
      }
   }
}
