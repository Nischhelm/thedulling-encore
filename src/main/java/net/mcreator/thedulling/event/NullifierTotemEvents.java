package net.mcreator.thedulling.event;

import java.util.Iterator;
import java.util.UUID;
import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.entity.NullifierHeartEntity;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.network.NullifierTotemActivationS2CPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class NullifierTotemEvents {
   public static final String ACTIVE_TOTEM_HEART_TAG = "TheDullingActiveNullifierTotemHeart";

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onLivingDeath(LivingDeathEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         NullifierHeartEntity heart = findActiveTotemHeart(player);
         if (heart != null && heart.isAlive()) {
            if (!playerHasNullifierTotem(player)) {
               heart.discardFromTotemUse();
               clearStoredHeart(player);
            } else if (!consumeOneNullifierTotem(player)) {
               heart.discardFromTotemUse();
               clearStoredHeart(player);
            } else {
               event.setCanceled(true);
               double x = heart.getX();
               double y = heart.getY();
               double z = heart.getZ();
               float yaw = player.getYRot();
               float pitch = player.getXRot();
               heart.discardFromTotemUse();
               clearStoredHeart(player);
               player.setHealth(1.0F);
               player.setDeltaMovement(0.0, 0.0, 0.0);
               player.fallDistance = 0.0F;
               player.extinguishFire();
               player.removeAllEffects();
               player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 900, 1));
               player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1));
               player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 800, 0));
               player.teleportTo((ServerLevel)player.level(), x, y, z, yaw, pitch);
               player.level().playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
               if (DullingNetwork.CHANNEL != null) {
                  DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new NullifierTotemActivationS2CPacket());
               }

               player.containerMenu.broadcastChanges();
            }
         }
      }
   }

   public static void discardActiveTotemHeart(ServerPlayer player) {
      NullifierHeartEntity heart = findActiveTotemHeart(player);
      if (heart != null) {
         heart.discardFromTotemUse();
      }

      clearStoredHeart(player);
   }

   public static NullifierHeartEntity findActiveTotemHeart(ServerPlayer player) {
      CompoundTag data = player.getPersistentData();
      if (data.hasUUID("TheDullingActiveNullifierTotemHeart")) {
         if (findEntityByUUID(player, data.getUUID("TheDullingActiveNullifierTotemHeart")) instanceof NullifierHeartEntity heart
            && heart.isTotemHeart()
            && heart.getTotemOwnerUUID().isPresent()
            && heart.getTotemOwnerUUID().get().equals(player.getUUID())) {
            return heart;
         }

         data.remove("TheDullingActiveNullifierTotemHeart");
      }

      if (player.level() instanceof ServerLevel serverLevel) {
         Iterator var7 = serverLevel.getEntitiesOfClass(
               NullifierHeartEntity.class,
               player.getBoundingBox().inflate(80.0),
               heartx -> heartx.isTotemHeart() && heartx.getTotemOwnerUUID().isPresent() && heartx.getTotemOwnerUUID().get().equals(player.getUUID())
            )
            .iterator();
         if (var7.hasNext()) {
            NullifierHeartEntity heart = (NullifierHeartEntity)var7.next();
            player.getPersistentData().putUUID("TheDullingActiveNullifierTotemHeart", heart.getUUID());
            return heart;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static Entity findEntityByUUID(ServerPlayer player, UUID uuid) {
      MinecraftServer server = player.getServer();
      if (server == null) {
         return null;
      } else {
         for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(uuid);
            if (entity != null) {
               return entity;
            }
         }

         return null;
      }
   }

   private static void clearStoredHeart(ServerPlayer player) {
      player.getPersistentData().remove("TheDullingActiveNullifierTotemHeart");
   }

   private static boolean playerHasNullifierTotem(ServerPlayer player) {
      Item totem = (Item)ThedullingModItems.NULLIFIER_TOTEM.get();

      for (ItemStack stack : player.getInventory().items) {
         if (!stack.isEmpty() && stack.getItem() == totem) {
            return true;
         }
      }

      for (ItemStack stackx : player.getInventory().offhand) {
         if (!stackx.isEmpty() && stackx.getItem() == totem) {
            return true;
         }
      }

      return false;
   }

   private static boolean consumeOneNullifierTotem(ServerPlayer player) {
      Item totem = (Item)ThedullingModItems.NULLIFIER_TOTEM.get();

      for (ItemStack stack : player.getInventory().items) {
         if (!stack.isEmpty() && stack.getItem() == totem) {
            stack.shrink(1);
            player.getInventory().setChanged();
            return true;
         }
      }

      for (ItemStack stackx : player.getInventory().offhand) {
         if (!stackx.isEmpty() && stackx.getItem() == totem) {
            stackx.shrink(1);
            player.getInventory().setChanged();
            return true;
         }
      }

      return false;
   }
}
