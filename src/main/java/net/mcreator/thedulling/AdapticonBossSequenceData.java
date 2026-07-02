package net.mcreator.thedulling;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public final class AdapticonBossSequenceData extends SavedData {
   public static final String DATA_NAME = "thedulling_adapticon_boss_sequence";
   private boolean bossAvailable = false;
   private int countdownTicks = 12000;
   private int extraMinutes = 0;
   private boolean meteorPending = false;
   private int meteorPendingTicks = 0;
   private UUID targetPlayerUuid = null;
   private boolean firstSpawnDialogueCompleted = false;
   private boolean adapticonArenaReady = false;
   private int adapticonBeaconX = 0;
   private int adapticonBeaconY = 281;
   private int adapticonBeaconZ = 0;

   public static AdapticonBossSequenceData get(ServerLevel overworld) {
      return (AdapticonBossSequenceData)overworld.getDataStorage()
         .computeIfAbsent(AdapticonBossSequenceData::load, AdapticonBossSequenceData::new, "thedulling_adapticon_boss_sequence");
   }

   public static AdapticonBossSequenceData load(CompoundTag tag) {
      AdapticonBossSequenceData data = new AdapticonBossSequenceData();
      data.bossAvailable = tag.getBoolean("BossAvailable");
      data.countdownTicks = tag.contains("CountdownTicks") ? tag.getInt("CountdownTicks") : 12000;
      data.extraMinutes = tag.getInt("ExtraMinutes");
      data.meteorPending = tag.getBoolean("MeteorPending");
      data.meteorPendingTicks = tag.getInt("MeteorPendingTicks");
      data.firstSpawnDialogueCompleted = tag.getBoolean("FirstSpawnDialogueCompleted");
      if (tag.hasUUID("TargetPlayerUuid")) {
         data.targetPlayerUuid = tag.getUUID("TargetPlayerUuid");
      }

      data.adapticonArenaReady = tag.getBoolean("AdapticonArenaReady");
      data.adapticonBeaconX = tag.contains("AdapticonBeaconX") ? tag.getInt("AdapticonBeaconX") : 0;
      data.adapticonBeaconY = tag.contains("AdapticonBeaconY") ? tag.getInt("AdapticonBeaconY") : 281;
      data.adapticonBeaconZ = tag.contains("AdapticonBeaconZ") ? tag.getInt("AdapticonBeaconZ") : 0;
      return data;
   }

   public CompoundTag save(CompoundTag tag) {
      tag.putBoolean("BossAvailable", this.bossAvailable);
      tag.putInt("CountdownTicks", this.countdownTicks);
      tag.putInt("ExtraMinutes", this.extraMinutes);
      tag.putBoolean("MeteorPending", this.meteorPending);
      tag.putInt("MeteorPendingTicks", this.meteorPendingTicks);
      tag.putBoolean("FirstSpawnDialogueCompleted", this.firstSpawnDialogueCompleted);
      if (this.targetPlayerUuid != null) {
         tag.putUUID("TargetPlayerUuid", this.targetPlayerUuid);
      }

      tag.putBoolean("AdapticonArenaReady", this.adapticonArenaReady);
      tag.putInt("AdapticonBeaconX", this.adapticonBeaconX);
      tag.putInt("AdapticonBeaconY", this.adapticonBeaconY);
      tag.putInt("AdapticonBeaconZ", this.adapticonBeaconZ);
      return tag;
   }

   public boolean hasFirstSpawnDialogueCompleted() {
      return this.firstSpawnDialogueCompleted;
   }

   public void setFirstSpawnDialogueCompleted(boolean completed) {
      this.firstSpawnDialogueCompleted = completed;
      this.setDirty();
   }

   public boolean isBossAvailable() {
      return this.bossAvailable;
   }

   public void setBossAvailable(boolean bossAvailable) {
      this.bossAvailable = bossAvailable;
      this.setDirty();
   }

   public int getCountdownTicks() {
      return this.countdownTicks;
   }

   public void setCountdownTicks(int countdownTicks) {
      this.countdownTicks = Math.max(0, countdownTicks);
      this.setDirty();
   }

   public int getExtraMinutes() {
      return this.extraMinutes;
   }

   public void setExtraMinutes(int extraMinutes) {
      this.extraMinutes = Math.max(0, extraMinutes);
      this.setDirty();
   }

   public boolean isMeteorPending() {
      return this.meteorPending;
   }

   public void setMeteorPending(boolean meteorPending) {
      this.meteorPending = meteorPending;
      this.setDirty();
   }

   public int getMeteorPendingTicks() {
      return this.meteorPendingTicks;
   }

   public void setMeteorPendingTicks(int meteorPendingTicks) {
      this.meteorPendingTicks = Math.max(0, meteorPendingTicks);
      this.setDirty();
   }

   public UUID getTargetPlayerUuid() {
      return this.targetPlayerUuid;
   }

   public void setTargetPlayerUuid(UUID targetPlayerUuid) {
      this.targetPlayerUuid = targetPlayerUuid;
      this.setDirty();
   }

   public void clearTargetPlayer() {
      this.targetPlayerUuid = null;
      this.setDirty();
   }

   public boolean isAdapticonArenaReady() {
      return this.adapticonArenaReady;
   }

   public void setAdapticonArenaReady(boolean ready) {
      this.adapticonArenaReady = ready;
      this.setDirty();
   }

   public int getAdapticonBeaconX() {
      return this.adapticonBeaconX;
   }

   public int getAdapticonBeaconY() {
      return this.adapticonBeaconY;
   }

   public int getAdapticonBeaconZ() {
      return this.adapticonBeaconZ;
   }

   public void setAdapticonBeaconPos(BlockPos pos) {
      if (pos != null) {
         this.adapticonBeaconX = pos.getX();
         this.adapticonBeaconY = pos.getY();
         this.adapticonBeaconZ = pos.getZ();
         this.setDirty();
      }
   }

   public void clearAdapticonArena() {
      this.adapticonArenaReady = false;
      this.adapticonBeaconX = 0;
      this.adapticonBeaconY = 281;
      this.adapticonBeaconZ = 0;
      this.setDirty();
   }
}
