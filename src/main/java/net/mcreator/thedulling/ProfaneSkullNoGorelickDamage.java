package net.mcreator.thedulling;

import net.mcreator.thedulling.item.ProfaneSkullItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class ProfaneSkullNoGorelickDamage {
   private static final TagKey<EntityType<?>> GORELICK_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "gorelick"));

   private static boolean isWearingProfaneSkull(Player player) {
      ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
      return head.getItem() instanceof ProfaneSkullItem;
   }

   private static boolean isGorelick(LivingEntity target) {
      return target.getType().is(GORELICK_TAG);
   }

   @SubscribeEvent
   public static void onAttackEntity(AttackEntityEvent event) {
      Player player = event.getEntity();
      if (event.getTarget() instanceof LivingEntity target) {
         if (!player.level().isClientSide()) {
            if (isWearingProfaneSkull(player) && isGorelick(target)) {
               event.setCanceled(true);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLivingAttack(LivingAttackEvent event) {
      LivingEntity target = event.getEntity();
      if (!target.level().isClientSide()) {
         DamageSource source = event.getSource();
         if (source.getEntity() instanceof Player player) {
            if (isWearingProfaneSkull(player) && isGorelick(target)) {
               event.setCanceled(true);
            }
         }
      }
   }
}
