package net.mcreator.thedulling.event;

import java.util.ArrayList;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class MeatCleaverEvents {
   @SubscribeEvent
   public static void onLivingDrops(LivingDropsEvent event) {
      if (event.getEntity() instanceof Animal) {
         if (event.getSource().getEntity() instanceof LivingEntity attacker) {
            ItemStack main = attacker.getMainHandItem();
            ItemStack off = attacker.getOffhandItem();
            if (isMeatCleaver(main) || isMeatCleaver(off)) {
               Level level = event.getEntity().level();

               for (ItemEntity original : new ArrayList<>(event.getDrops())) {
                  for (int i = 0; i < 3; i++) {
                     ItemEntity extra = new ItemEntity(level, original.getX(), original.getY(), original.getZ(), original.getItem().copy());
                     extra.setDeltaMovement(original.getDeltaMovement());
                     event.getDrops().add(extra);
                  }
               }
            }
         }
      }
   }

   private static boolean isMeatCleaver(ItemStack stack) {
      return !stack.isEmpty() && stack.getItem() == ThedullingModItems.MEAT_CLEAVER.get();
   }
}
