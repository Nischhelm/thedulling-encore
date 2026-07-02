package net.mcreator.thedulling.block.entity;

import net.mcreator.thedulling.ThedullingModBlockEntities;
import net.mcreator.thedulling.item.IlkItem;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

public class DisplayCageBlockEntity extends BlockEntity {
   private ItemStack storedIlk = ItemStack.EMPTY;
   private LivingEntity previewEntity;
   private String previewEntityId = "";

   public DisplayCageBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ThedullingModBlockEntities.DISPLAY_CAGE.get(), pos, state);
   }

   public ItemStack getStoredIlk() {
      return this.storedIlk;
   }

   public boolean hasStoredIlk() {
      return !this.storedIlk.isEmpty() && this.storedIlk.getItem() instanceof IlkItem && IlkItem.hasStoredEntity(this.storedIlk);
   }

   public void setStoredIlk(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         this.storedIlk = stack.copy();
         this.storedIlk.setCount(1);
      } else {
         this.storedIlk = ItemStack.EMPTY;
      }

      this.clearPreviewCache();
      this.sync();
   }

   private void clearPreviewCache() {
      this.previewEntity = null;
      this.previewEntityId = "";
   }

   private void sync() {
      this.setChanged();
      if (this.level != null && !this.level.isClientSide) {
         BlockState state = this.getBlockState();
         this.level.sendBlockUpdated(this.worldPosition, state, state, 3);
      }
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      if (!this.storedIlk.isEmpty()) {
         tag.put("StoredIlk", this.storedIlk.save(new CompoundTag()));
      }
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      if (tag.contains("StoredIlk")) {
         this.storedIlk = ItemStack.of(tag.getCompound("StoredIlk"));
      } else {
         this.storedIlk = ItemStack.EMPTY;
      }

      this.clearPreviewCache();
   }

   public CompoundTag getUpdateTag() {
      return this.saveWithoutMetadata();
   }

   public ClientboundBlockEntityDataPacket getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }

   @Nullable
   public LivingEntity getOrCreatePreviewEntity() {
      if (this.level == null || !this.level.isClientSide) {
         return null;
      } else if (!this.hasStoredIlk()) {
         this.clearPreviewCache();
         return null;
      } else {
         String id = IlkItem.getStoredEntityId(this.storedIlk);
         if (id.isEmpty()) {
            this.clearPreviewCache();
            return null;
         } else if (this.previewEntity != null && id.equals(this.previewEntityId) && !this.previewEntity.isRemoved()) {
            return this.previewEntity;
         } else {
            EntityType<?> type = (EntityType<?>)ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.fromNamespaceAndPath(id));
            if (type == null) {
               return null;
            } else if (type.create(this.level) instanceof LivingEntity living) {
               living.setPos(0.0, 0.0, 0.0);
               living.setYRot(0.0F);
               living.yRotO = 0.0F;
               living.setXRot(0.0F);
               living.xRotO = 0.0F;
               living.yHeadRot = 0.0F;
               living.yHeadRotO = 0.0F;
               living.yBodyRot = 0.0F;
               living.yBodyRotO = 0.0F;
               living.setCustomNameVisible(false);
               living.setSilent(true);
               this.previewEntity = living;
               this.previewEntityId = id;
               return this.previewEntity;
            } else {
               return null;
            }
         }
      }
   }
}
