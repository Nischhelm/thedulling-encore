package net.mcreator.thedulling;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

public class FirstbornBossSequenceData extends SavedData {
   private static final String DATA_NAME = "thedulling_firstborn_boss_sequence";
   private static final String INVITATION_DELIVERED_TAG = "InvitationDelivered";
   private static final String BEACON_UNLOCKED_TAG = "BeaconUnlocked";
   private static final String SPAWN_SEQUENCE_ACTIVE_TAG = "SpawnSequenceActive";
   private static final String FIGHT_ACTIVE_TAG = "FightActive";
   private static final String TARGET_PLAYER_UUID_TAG = "TargetPlayerUuid";
   private static final String SPAWN_SEQUENCE_TICKS_TAG = "SpawnSequenceTicks";
   private boolean invitationDelivered = false;
   private boolean beaconUnlocked = false;
   private boolean spawnSequenceActive = false;
   private boolean fightActive = false;
   private UUID targetPlayerUuid = null;
   private int spawnSequenceTicks = 0;

   public static FirstbornBossSequenceData get(ServerLevel level) {
      ServerLevel overworld = level.getServer().getLevel(Level.OVERWORLD);
      if (overworld == null) {
         throw new IllegalStateException("Overworld not present while accessing FirstbornBossSequenceData");
      } else {
         return (FirstbornBossSequenceData)overworld.getDataStorage()
            .computeIfAbsent(FirstbornBossSequenceData::load, FirstbornBossSequenceData::new, "thedulling_firstborn_boss_sequence");
      }
   }

   private static FirstbornBossSequenceData load(CompoundTag tag) {
      FirstbornBossSequenceData data = new FirstbornBossSequenceData();
      data.invitationDelivered = tag.getBoolean("InvitationDelivered");
      data.beaconUnlocked = tag.getBoolean("BeaconUnlocked");
      data.spawnSequenceActive = tag.getBoolean("SpawnSequenceActive");
      data.fightActive = tag.getBoolean("FightActive");
      data.spawnSequenceTicks = Math.max(0, tag.getInt("SpawnSequenceTicks"));
      if (tag.hasUUID("TargetPlayerUuid")) {
         data.targetPlayerUuid = tag.getUUID("TargetPlayerUuid");
      }

      return data;
   }

   public CompoundTag save(CompoundTag tag) {
      tag.putBoolean("InvitationDelivered", this.invitationDelivered);
      tag.putBoolean("BeaconUnlocked", this.beaconUnlocked);
      tag.putBoolean("SpawnSequenceActive", this.spawnSequenceActive);
      tag.putBoolean("FightActive", this.fightActive);
      tag.putInt("SpawnSequenceTicks", this.spawnSequenceTicks);
      if (this.targetPlayerUuid != null) {
         tag.putUUID("TargetPlayerUuid", this.targetPlayerUuid);
      }

      return tag;
   }

   public boolean hasInvitationDelivered() {
      return this.invitationDelivered;
   }

   public void setInvitationDelivered(boolean invitationDelivered) {
      if (this.invitationDelivered != invitationDelivered) {
         this.invitationDelivered = invitationDelivered;
         this.setDirty();
      }
   }

   public boolean isBeaconUnlocked() {
      return this.beaconUnlocked;
   }

   public void setBeaconUnlocked(boolean beaconUnlocked) {
      if (this.beaconUnlocked != beaconUnlocked) {
         this.beaconUnlocked = beaconUnlocked;
         this.setDirty();
      }
   }

   public boolean isSpawnSequenceActive() {
      return this.spawnSequenceActive;
   }

   public void setSpawnSequenceActive(boolean spawnSequenceActive) {
      if (this.spawnSequenceActive != spawnSequenceActive) {
         this.spawnSequenceActive = spawnSequenceActive;
         this.setDirty();
      }
   }

   public boolean isFightActive() {
      return this.fightActive;
   }

   public void setFightActive(boolean fightActive) {
      if (this.fightActive != fightActive) {
         this.fightActive = fightActive;
         this.setDirty();
      }
   }

   public UUID getTargetPlayerUuid() {
      return this.targetPlayerUuid;
   }

   public void setTargetPlayerUuid(UUID targetPlayerUuid) {
      if (targetPlayerUuid == null) {
         this.clearTargetPlayer();
      } else if (!targetPlayerUuid.equals(this.targetPlayerUuid)) {
         this.targetPlayerUuid = targetPlayerUuid;
         this.setDirty();
      }
   }

   public int getSpawnSequenceTicks() {
      return this.spawnSequenceTicks;
   }

   public void setSpawnSequenceTicks(int spawnSequenceTicks) {
      spawnSequenceTicks = Math.max(0, spawnSequenceTicks);
      if (this.spawnSequenceTicks != spawnSequenceTicks) {
         this.spawnSequenceTicks = spawnSequenceTicks;
         this.setDirty();
      }
   }

   public void clearTargetPlayer() {
      if (this.targetPlayerUuid != null) {
         this.targetPlayerUuid = null;
         this.setDirty();
      }
   }
}
