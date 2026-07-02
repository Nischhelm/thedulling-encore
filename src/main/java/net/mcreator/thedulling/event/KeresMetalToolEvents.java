package net.mcreator.thedulling.event;

import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.BreakSpeed;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class KeresMetalToolEvents {
   private static final UUID KERES_BLOCK_REACH_UUID = UUID.fromString("20e7b6c5-8a03-4c0b-a7d2-992bb14b48b1");
   private static final UUID KERES_ENTITY_REACH_UUID = UUID.fromString("2f7f0f8e-4cf9-4f9a-92d2-24822d9737c4");
   private static final String KERES_BLOCK_REACH_NAME = "Keres metal high altitude block reach";
   private static final String KERES_ENTITY_REACH_NAME = "Keres metal high altitude entity reach";
   private static final double REACH_HEIGHT_Y = 80.0;
   private static final double DAMAGE_SPEED_THRESHOLD = 0.04;
   private static final double DAMAGE_SPEED_SCALING = 6.0;

   @SubscribeEvent
   public static void onBreakSpeed(BreakSpeed event) {
      Player player = event.getEntity();
      ItemStack stack = player.getMainHandItem();
      if (isKeresMiningTool(stack)) {
         if (player.level().canSeeSky(player.blockPosition())) {
            event.setNewSpeed(event.getNewSpeed() * 1.5F);
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Player player = event.player;
         boolean shouldHaveReach = isKeresToolOrWeapon(player.getMainHandItem()) && player.getY() > 80.0;
         updateReachModifier(
            player.getAttribute((Attribute)ForgeMod.BLOCK_REACH.get()), KERES_BLOCK_REACH_UUID, "Keres metal high altitude block reach", shouldHaveReach
         );
         updateReachModifier(
            player.getAttribute((Attribute)ForgeMod.ENTITY_REACH.get()), KERES_ENTITY_REACH_UUID, "Keres metal high altitude entity reach", shouldHaveReach
         );
      }
   }

   private static void updateReachModifier(AttributeInstance attribute, UUID uuid, String name, boolean active) {
      if (attribute != null) {
         AttributeModifier existing = attribute.getModifier(uuid);
         if (active) {
            if (existing == null) {
               double bonus = attribute.getBaseValue() * 0.5;
               attribute.addTransientModifier(new AttributeModifier(uuid, name, bonus, Operation.ADDITION));
            }
         } else if (existing != null) {
            attribute.removeModifier(uuid);
         }
      }
   }

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      if (event.getSource().getEntity() instanceof Player player) {
         ItemStack stack = player.getMainHandItem();
         if (isKeresVelocityWeapon(stack)) {
            double horizontalSpeed = player.getDeltaMovement().horizontalDistance();
            if (!(horizontalSpeed <= 0.04)) {
               double excessSpeed = horizontalSpeed - 0.04;
               float multiplier = (float)(1.0 + excessSpeed * 6.0);
               event.setAmount(event.getAmount() * multiplier);
            }
         }
      }
   }

   private static boolean isKeresMiningTool(ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      } else {
         Item item = stack.getItem();
         return item == ThedullingModItems.KERES_METAL_PICKAXE.get()
            || item == ThedullingModItems.KERES_METAL_SHOVEL.get()
            || item == ThedullingModItems.KERES_METAL_HOE.get()
            || item == ThedullingModItems.KERES_METAL_AXE.get();
      }
   }

   private static boolean isKeresToolOrWeapon(ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      } else {
         Item item = stack.getItem();
         return item == ThedullingModItems.KERES_METAL_PICKAXE.get()
            || item == ThedullingModItems.KERES_METAL_SHOVEL.get()
            || item == ThedullingModItems.KERES_METAL_HOE.get()
            || item == ThedullingModItems.KERES_METAL_AXE.get()
            || item == ThedullingModItems.KERES_METAL_SWORD.get();
      }
   }

   private static boolean isKeresVelocityWeapon(ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      } else {
         Item item = stack.getItem();
         return item == ThedullingModItems.KERES_METAL_AXE.get() || item == ThedullingModItems.KERES_METAL_SWORD.get();
      }
   }
}
