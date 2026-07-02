package net.mcreator.thedulling;

import java.util.UUID;
import net.mcreator.thedulling.network.EnchantedSyncS2CPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraftforge.event.entity.EntityEvent.Size;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class EnchantedLivingHandler {
   public static final String ENCHANTED_TAG = "thedulling_enchanted";
   private static final String NBT_APPLIED = "thedulling_enchanted_applied";
   private static final UUID MOD_MAX_HP = UUID.fromString("7d2b2f0a-9f5e-4f2e-bf66-9b54a8d8a2a1");
   private static final UUID MOD_ARMOR = UUID.fromString("2c2b3b1c-5fd1-4b3e-a8e5-34b59b8b4a11");
   private static final UUID MOD_DAMAGE = UUID.fromString("d9c7c2e6-2b2f-4c5e-8b21-99d3a2e5d0e2");
   private static final UUID MOD_SPEED = UUID.fromString("a2d1c6a8-6f8b-4db5-b0b7-2d2f4b6a1c90");
   private static final UUID MOD_KBR = UUID.fromString("9a1e3f5c-1b2a-4a9d-bb2e-6c8f1a3d5e7b");
   private static final UUID MOD_FOLLOW = UUID.fromString("4c1a9b2e-7d3f-4b5a-8c6d-1e2f3a4b5c6d");

   public static boolean isEnchanted(LivingEntity e) {
      return e != null && e.getTags().contains("thedulling_enchanted");
   }

   public static void setEnchanted(LivingEntity e, boolean value) {
      if (e != null) {
         if (value) {
            e.addTag("thedulling_enchanted");
         } else {
            e.removeTag("thedulling_enchanted");
         }
      }
   }

   private static void syncToClients(LivingEntity e, boolean enchanted) {
      ThedullingMod.PACKET_HANDLER.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> e), new EnchantedSyncS2CPacket(e.getId(), enchanted));
   }

   @SubscribeEvent
   public static void onStartTracking(StartTracking event) {
      if (event.getEntity() instanceof ServerPlayer sp) {
         if (event.getTarget() instanceof LivingEntity le) {
            if (!le.level().isClientSide) {
               boolean enchanted = isEnchanted(le);
               ThedullingMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> sp), new EnchantedSyncS2CPacket(le.getId(), enchanted));
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLivingTick(LivingTickEvent event) {
      LivingEntity e = event.getEntity();
      if (!e.level().isClientSide) {
         boolean tagged = isEnchanted(e);
         boolean applied = e.getPersistentData().getBoolean("thedulling_enchanted_applied");
         if (tagged && !applied) {
            float oldMax = e.getMaxHealth();
            float pct = oldMax > 0.0F ? e.getHealth() / oldMax : 1.0F;
            ThedullingMod.LOGGER.info("Enchanted APPLY: " + e.getName().getString());
            applyMods(e);
            float newMax = e.getMaxHealth();
            e.setHealth(Math.max(1.0F, Math.min(newMax, pct * newMax)));
            e.getPersistentData().putBoolean("thedulling_enchanted_applied", true);
            e.refreshDimensions();
            syncToClients(e, true);
         } else if (!tagged && applied) {
            float oldMax = e.getMaxHealth();
            float pct = oldMax > 0.0F ? e.getHealth() / oldMax : 1.0F;
            ThedullingMod.LOGGER.info("Enchanted REMOVE: " + e.getName().getString());
            removeMods(e);
            float newMax = e.getMaxHealth();
            e.setHealth(Math.max(1.0F, Math.min(newMax, pct * newMax)));
            e.getPersistentData().putBoolean("thedulling_enchanted_applied", false);
            e.refreshDimensions();
            syncToClients(e, false);
         }
      }
   }

   @SubscribeEvent
   public static void onEntitySize(Size event) {
      if (event.getEntity() instanceof LivingEntity e) {
         if (!e.level().isClientSide) {
            if (isEnchanted(e)) {
               event.setNewSize(event.getNewSize().scale(1.2F));
               event.setNewEyeHeight(event.getNewEyeHeight() * 1.2F);
            }
         }
      }
   }

   private static void applyMods(LivingEntity e) {
      addOrReplace(e, Attributes.MAX_HEALTH, MOD_MAX_HP, "thedulling_enchanted_max_health", 0.5, Operation.MULTIPLY_BASE);
      addOrReplace(e, Attributes.MOVEMENT_SPEED, MOD_SPEED, "thedulling_enchanted_speed", 0.15, Operation.MULTIPLY_BASE);
      if (getInst(e, Attributes.FOLLOW_RANGE) != null) {
         addOrReplace(e, Attributes.FOLLOW_RANGE, MOD_FOLLOW, "thedulling_enchanted_follow", 8.0, Operation.ADDITION);
      }

      AttributeInstance armor = getInst(e, Attributes.ARMOR);
      if (armor != null && armor.getBaseValue() > 0.0) {
         addOrReplace(e, Attributes.ARMOR, MOD_ARMOR, "thedulling_enchanted_armor", 0.1, Operation.MULTIPLY_BASE);
      } else {
         removeByUuid(e, Attributes.ARMOR, MOD_ARMOR);
      }

      AttributeInstance dmg = getInst(e, Attributes.ATTACK_DAMAGE);
      if (dmg != null && dmg.getBaseValue() > 0.0) {
         addOrReplace(e, Attributes.ATTACK_DAMAGE, MOD_DAMAGE, "thedulling_enchanted_damage", 1.0, Operation.ADDITION);
      } else {
         removeByUuid(e, Attributes.ATTACK_DAMAGE, MOD_DAMAGE);
      }

      AttributeInstance kbr = getInst(e, Attributes.KNOCKBACK_RESISTANCE);
      if (kbr != null) {
         double base = kbr.getBaseValue();
         if (base < 1.0) {
            double add = Math.min(0.1, 1.0 - base);
            if (add > 0.0) {
               addOrReplace(e, Attributes.KNOCKBACK_RESISTANCE, MOD_KBR, "thedulling_enchanted_kbr", add, Operation.ADDITION);
            } else {
               removeByUuid(e, Attributes.KNOCKBACK_RESISTANCE, MOD_KBR);
            }
         } else {
            removeByUuid(e, Attributes.KNOCKBACK_RESISTANCE, MOD_KBR);
         }
      }
   }

   private static void removeMods(LivingEntity e) {
      removeByUuid(e, Attributes.MAX_HEALTH, MOD_MAX_HP);
      removeByUuid(e, Attributes.ARMOR, MOD_ARMOR);
      removeByUuid(e, Attributes.ATTACK_DAMAGE, MOD_DAMAGE);
      removeByUuid(e, Attributes.MOVEMENT_SPEED, MOD_SPEED);
      removeByUuid(e, Attributes.KNOCKBACK_RESISTANCE, MOD_KBR);
      removeByUuid(e, Attributes.FOLLOW_RANGE, MOD_FOLLOW);
   }

   private static AttributeInstance getInst(LivingEntity e, Attribute attr) {
      return e.getAttribute(attr);
   }

   private static void addOrReplace(LivingEntity e, Attribute attr, UUID id, String name, double amount, Operation op) {
      AttributeInstance inst = getInst(e, attr);
      if (inst != null) {
         AttributeModifier existing = inst.getModifier(id);
         if (existing != null) {
            inst.removeModifier(id);
         }

         inst.addPermanentModifier(new AttributeModifier(id, name, amount, op));
      }
   }

   private static void removeByUuid(LivingEntity e, Attribute attr, UUID id) {
      AttributeInstance inst = getInst(e, attr);
      if (inst != null) {
         if (inst.getModifier(id) != null) {
            inst.removeModifier(id);
         }
      }
   }
}
