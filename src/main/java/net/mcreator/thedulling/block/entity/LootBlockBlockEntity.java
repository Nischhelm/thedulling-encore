package net.mcreator.thedulling.block.entity;

import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.ThedullingModBlockEntities;
import net.mcreator.thedulling.VfxWaveManager;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Component.Serializer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class LootBlockBlockEntity extends BlockEntity {
   private Component bossName = Component.literal("Unknown Boss");
   private final List<ItemStack> storedLoot = new ArrayList<>();
   private int storedXp = 0;

   public LootBlockBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ThedullingModBlockEntities.LOOT_BLOCK.get(), pos, state);
   }

   public Component getLootBlockDisplayName() {
      return Component.empty().append(this.bossName.copy()).append(Component.literal("'s Loot Block"));
   }

   public void setBossLoot(Component bossName, List<ItemStack> loot, int xp) {
      this.bossName = bossName == null ? Component.literal("Unknown Boss") : bossName.copy();
      this.storedLoot.clear();

      for (ItemStack stack : loot) {
         if (!stack.isEmpty()) {
            this.storedLoot.add(stack.copy());
         }
      }

      this.storedXp = Math.max(0, xp);
      this.sync();
   }

   public void openLoot(ServerLevel level, BlockPos pos) {
      Vec3 center = Vec3.atCenterOf(pos);

      for (ItemStack stack : this.storedLoot) {
         if (!stack.isEmpty()) {
            Containers.dropItemStack(level, center.x, center.y, center.z, stack.copy());
         }
      }

      if (this.storedXp > 0) {
         ExperienceOrb.award(level, center, this.storedXp);
      }

      VfxWaveManager.startAirWave(level, center, 2.5, 12);
      level.playSound(null, pos, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 1.0F, 1.6F);
      level.removeBlock(pos, false);
   }

   private void sync() {
      this.setChanged();
      if (this.level != null) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
      }
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putString("BossName", Serializer.toJson(this.bossName));
      ListTag lootList = new ListTag();

      for (ItemStack stack : this.storedLoot) {
         if (!stack.isEmpty()) {
            lootList.add(stack.save(new CompoundTag()));
         }
      }

      tag.put("StoredLoot", lootList);
      tag.putInt("StoredXp", this.storedXp);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      if (tag.contains("BossName", 8)) {
         try {
            Component parsed = Serializer.fromJson(tag.getString("BossName"));
            this.bossName = (Component)(parsed != null ? parsed : Component.literal("Unknown Boss"));
         } catch (Exception var5) {
            this.bossName = Component.literal("Unknown Boss");
         }
      } else {
         this.bossName = Component.literal("Unknown Boss");
      }

      this.storedLoot.clear();
      if (tag.contains("StoredLoot", 9)) {
         ListTag lootList = tag.getList("StoredLoot", 10);

         for (int i = 0; i < lootList.size(); i++) {
            ItemStack stack = ItemStack.of(lootList.getCompound(i));
            if (!stack.isEmpty()) {
               this.storedLoot.add(stack);
            }
         }
      }

      this.storedXp = Math.max(0, tag.getInt("StoredXp"));
   }

   public CompoundTag getUpdateTag() {
      return this.saveWithoutMetadata();
   }

   public Packet<ClientGamePacketListener> getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }
}
