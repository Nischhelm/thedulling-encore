package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.ScreenShakeS2CPacket;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.network.KeresLeaderSpawnVfxS2CPacket;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PlayMessages.SpawnEntity;
import net.minecraftforge.registries.ForgeRegistries;

public class KeresLeaderEntity extends KerEntity {
   public static final String BOSS_BAR_NAME = "Keres Leader";
   private static final int SPAWN_CUTSCENE_TICKS = 50;
   private static final double SPAWN_CUTSCENE_RANGE = 80.0;
   private boolean playedSpawnCutscene = false;
   private final ServerBossEvent bossInfo = new ServerBossEvent(Component.literal("Keres Leader"), BossBarColor.RED, BossBarOverlay.PROGRESS);

   public KeresLeaderEntity(SpawnEntity packet, Level world) {
      this((EntityType<KeresLeaderEntity>)ThedullingModEntities.KERES_LEADER.get(), world);
   }

   public KeresLeaderEntity(EntityType<KeresLeaderEntity> type, Level world) {
      super(type, world);
      this.xpReward = 1800;
      this.setTexture("leaderkernewfinal");
      this.bossInfo.setDarkenScreen(false);
      this.bossInfo.setCreateWorldFog(false);
      this.bossInfo.setPlayBossMusic(false);
   }

   @Override
   public void baseTick() {
      super.baseTick();
      if (!this.level().isClientSide) {
         if (!this.playedSpawnCutscene && this.tickCount > 0) {
            this.playedSpawnCutscene = true;
            this.playSpawnCutscene();
         }

         this.bossInfo.setProgress(this.getHealth() / this.getMaxHealth());
      }
   }

   private void playSpawnCutscene() {
      if (this.level() instanceof ServerLevel level) {
         Vec3 var4 = this.position().add(0.0, (double)this.getBbHeight() * 0.5, 0.0);
         KeresLeaderSpawnVfxS2CPacket.sendToNearby(level, var4, 50, 1.0F, this.getRandom().nextLong(), 80.0);
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "leaderspawn"));
         if (sound != null) {
            level.playSound(null, this.getX(), this.getY(), this.getZ(), sound, this.getSoundSource(), 3.0F, 1.0F);
         }

         this.sendSpawnShakeNearby(level, var4);
      }
   }

   private void sendSpawnShakeNearby(ServerLevel level, Vec3 pos) {
      double rangeSqr = 6400.0;

      for (ServerPlayer player : level.players()) {
         if (player.distanceToSqr(pos.x, pos.y, pos.z) <= rangeSqr) {
            DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScreenShakeS2CPacket(50, 1.25F));
         }
      }
   }

   @Override
   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putBoolean("PlayedSpawnCutscene", this.playedSpawnCutscene);
   }

   @Override
   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      this.playedSpawnCutscene = compound.getBoolean("PlayedSpawnCutscene");
   }

   public void startSeenByPlayer(ServerPlayer player) {
      super.startSeenByPlayer(player);
      this.bossInfo.addPlayer(player);
   }

   public void stopSeenByPlayer(ServerPlayer player) {
      super.stopSeenByPlayer(player);
      this.bossInfo.removePlayer(player);
   }

   public void setCustomName(Component name) {
      super.setCustomName(name);
      this.bossInfo.setName((Component)(name != null ? name : Component.literal("Keres Leader")));
   }

   public void die(DamageSource source) {
      if (!this.level().isClientSide) {
         this.handleSpireDefeat();
      }

      super.die(source);
      this.bossInfo.removeAllPlayers();
   }

   private void handleSpireDefeat() {
      if (this.level() instanceof ServerLevel level) {
         if (level.getServer() != null) {
            ServerLevel overworld = level.getServer().getLevel(Level.OVERWORLD);
            if (overworld != null) {
               DullingWorldData data = DullingWorldData.get(overworld);
               if (data.isSpireActive()) {
                  data.deactivateSpire(overworld);
                  data.unlockKeresRevenge(level);
                  Component message = Component.literal("The Spire rests, but the Keres will seek revenge for your insolence.")
                     .withStyle(style -> style.withColor(16711680));

                  for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
                     player.sendSystemMessage(message);
                  }
               }
            }
         }
      }
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MOVEMENT_SPEED, 0.25)
         .add(Attributes.MAX_HEALTH, 200.0)
         .add(Attributes.ARMOR, 30.0)
         .add(Attributes.ATTACK_DAMAGE, 0.0)
         .add(Attributes.FOLLOW_RANGE, 48.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }
}
