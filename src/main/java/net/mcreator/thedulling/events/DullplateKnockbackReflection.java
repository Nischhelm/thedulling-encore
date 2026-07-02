package net.mcreator.thedulling.events;

import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber
public class DullplateKnockbackReflection {
   private static final float KB_PER_PIECE = 0.2F;
   private static final float MIN_DAMAGE = 0.0F;

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      LivingEntity victim = event.getEntity();
      if (!victim.level().isClientSide) {
         if (!(event.getAmount() <= 0.0F)) {
            Entity direct = event.getSource().getDirectEntity();
            Entity attackerEntity = event.getSource().getEntity();
            if (direct instanceof LivingEntity attacker) {
               if (attackerEntity == attacker) {
                  if (attacker != victim) {
                     int pieces = countDullplatePieces(victim);
                     if (pieces > 0) {
                        float strength = 0.2F * (float)pieces;
                        double dx = victim.getX() - attacker.getX();
                        double dz = victim.getZ() - attacker.getZ();
                        if (dx * dx + dz * dz < 1.0E-4) {
                           dx = victim.getRandom().nextDouble() - 0.5;
                           dz = victim.getRandom().nextDouble() - 0.5;
                        }

                        attacker.knockback((double)strength, dx, dz);
                        if (attacker instanceof Player) {
                           attacker.hurtMarked = true;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static int countDullplatePieces(LivingEntity entity) {
      int n = 0;
      if (isDullplate(entity.getItemBySlot(EquipmentSlot.HEAD))) {
         n++;
      }

      if (isDullplate(entity.getItemBySlot(EquipmentSlot.CHEST))) {
         n++;
      }

      if (isDullplate(entity.getItemBySlot(EquipmentSlot.LEGS))) {
         n++;
      }

      if (isDullplate(entity.getItemBySlot(EquipmentSlot.FEET))) {
         n++;
      }

      return n;
   }

   private static boolean isDullplate(ItemStack stack) {
      return stack.isEmpty()
         ? false
         : stack.getItem() == ThedullingModItems.DULLPLATE_ARMOR_HELMET.get()
            || stack.getItem() == ThedullingModItems.DULLPLATE_ARMOR_CHESTPLATE.get()
            || stack.getItem() == ThedullingModItems.DULLPLATE_ARMOR_LEGGINGS.get()
            || stack.getItem() == ThedullingModItems.DULLPLATE_ARMOR_BOOTS.get();
   }
}
