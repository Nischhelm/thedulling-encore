package net.mcreator.thedulling.events;

import net.mcreator.thedulling.entity.TheIncredidullEntity;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class DropHandler {
   @SubscribeEvent
   public static void onLivingDrops(LivingDropsEvent e) {
      if (e.getSource().getEntity() instanceof Player) {
         LivingEntity entity = e.getEntity();
         Level level = entity.level();
         if (!level.isClientSide) {
            ItemStack guaranteed = ItemStack.EMPTY;
            if (entity instanceof TheIncredidullEntity) {
               guaranteed = new ItemStack((ItemLike)ThedullingModItems.INCREDIBLE_CORE.get());
               ItemEntity drop = new ItemEntity(level, entity.getX(), entity.getY(), entity.getZ(), guaranteed);
               e.getDrops().add(drop);
            }
         }
      }
   }
}
