package net.mcreator.thedulling.event;

import net.mcreator.thedulling.util.ElderwoodWeaponEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class ElderwoodWeaponEvents {
   @SubscribeEvent
   public static void onLivingExperienceDrop(LivingExperienceDropEvent event) {
      if (event.getEntity() instanceof Mob) {
         Player player = event.getAttackingPlayer();
         if (player != null) {
            ItemStack held = player.getMainHandItem();
            if (ElderwoodWeaponEffects.isElderwoodWeapon(held)) {
               int originalXp = event.getDroppedExperience();
               if (originalXp > 0) {
                  event.setDroppedExperience((int)Math.ceil((double)originalXp * 1.2));
               }
            }
         }
      }
   }
}
