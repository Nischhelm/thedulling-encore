package net.mcreator.thedulling.block.entity;

import io.netty.buffer.Unpooled;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.mcreator.thedulling.ThedullingModBlockEntities;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.world.inventory.ReactorUIMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

public class AncientReactorBlockEntity extends BlockEntity implements MenuProvider {
   private final ItemStackHandler items = new ItemStackHandler(2) {
      public boolean isItemValid(int slot, ItemStack stack) {
         return slot != 0 ? true : !stack.isEmpty() && stack.is((Item)ThedullingModItems.ANCIENT_ENCHANTED_BOOK.get());
      }

      protected void onContentsChanged(int slot) {
         AncientReactorBlockEntity.this.setChanged();
         if (AncientReactorBlockEntity.this.level != null && !AncientReactorBlockEntity.this.level.isClientSide) {
            AncientReactorBlockEntity.this.level
               .sendBlockUpdated(
                  AncientReactorBlockEntity.this.worldPosition,
                  AncientReactorBlockEntity.this.getBlockState(),
                  AncientReactorBlockEntity.this.getBlockState(),
                  3
               );
         }
      }
   };
   private LazyOptional<IItemHandler> itemCap = LazyOptional.empty();

   public AncientReactorBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ThedullingModBlockEntities.ANCIENT_REACTOR.get(), pos, state);
   }

   public void onLoad() {
      super.onLoad();
      this.itemCap = LazyOptional.of(() -> this.items);
   }

   public void invalidateCaps() {
      super.invalidateCaps();
      this.itemCap.invalidate();
   }

   public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
      return cap == ForgeCapabilities.ITEM_HANDLER ? this.itemCap.cast() : super.getCapability(cap, side);
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.put("Items", this.items.serializeNBT());
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      if (tag.contains("Items")) {
         this.items.deserializeNBT(tag.getCompound("Items"));
      }
   }

   public Component getDisplayName() {
      return Component.translatable("block.thedulling.ancient_reactor");
   }

   @Nullable
   public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
      FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
      buf.writeBlockPos(this.worldPosition);
      return new ReactorUIMenu(id, inv, buf);
   }

   public boolean activate(@Nullable Player trigger) {
      if (this.level != null && !this.level.isClientSide) {
         ItemStack book = this.items.getStackInSlot(0);
         ItemStack target = this.items.getStackInSlot(1);
         if (!book.isEmpty() && book.is((Item)ThedullingModItems.ANCIENT_ENCHANTED_BOOK.get())) {
            if (target.isEmpty()) {
               return false;
            } else {
               Map<Enchantment, Integer> bookEnchs = EnchantmentHelper.getEnchantments(book);
               if (bookEnchs.isEmpty()) {
                  this.items.setStackInSlot(0, ItemStack.EMPTY);
                  return true;
               } else {
                  Map<Enchantment, Integer> targetEnchs = new HashMap<>(EnchantmentHelper.getEnchantments(target));
                  Map<Enchantment, Integer> remainingOnBook = new HashMap<>(bookEnchs);
                  boolean changed = false;

                  for (Entry<Enchantment, Integer> e : bookEnchs.entrySet()) {
                     Enchantment ench = e.getKey();
                     int lvl = e.getValue();
                     if (ench.canEnchant(target) && isCompatibleWithAll(ench, targetEnchs)) {
                        int current = targetEnchs.getOrDefault(ench, 0);
                        if (lvl > current) {
                           targetEnchs.put(ench, lvl);
                           remainingOnBook.remove(ench);
                           changed = true;
                        }
                     }
                  }

                  if (!changed) {
                     return false;
                  } else {
                     EnchantmentHelper.setEnchantments(targetEnchs, target);
                     this.items.setStackInSlot(1, target);
                     if (remainingOnBook.isEmpty()) {
                        this.items.setStackInSlot(0, ItemStack.EMPTY);
                     } else {
                        writeEnchantmentsBack(book, remainingOnBook);
                        this.items.setStackInSlot(0, book);
                     }

                     this.setChanged();
                     this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
                     return true;
                  }
               }
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean tryActivate(Level level, BlockPos pos, @Nullable Player trigger) {
      if (level.isClientSide) {
         return false;
      } else {
         if (level.getBlockEntity(pos) instanceof AncientReactorBlockEntity r && r.activate(trigger)) {
            return true;
         }

         return false;
      }
   }

   private static boolean isCompatibleWithAll(Enchantment candidate, Map<Enchantment, Integer> existing) {
      for (Enchantment other : existing.keySet()) {
         if (other != candidate && (!candidate.isCompatibleWith(other) || !other.isCompatibleWith(candidate))) {
            return false;
         }
      }

      return true;
   }

   private static void writeEnchantmentsBack(ItemStack book, Map<Enchantment, Integer> enchants) {
      CompoundTag tag = book.getOrCreateTag();
      String key = "StoredEnchantments";
      if (tag.contains("StoredEnchantments", 9)) {
         key = "StoredEnchantments";
      } else if (tag.contains("Enchantments", 9)) {
         key = "Enchantments";
      }

      ListTag list = new ListTag();

      for (Entry<Enchantment, Integer> e : enchants.entrySet()) {
         Enchantment ench = e.getKey();
         Integer lvl = e.getValue();
         ResourceLocation id = BuiltInRegistries.ENCHANTMENT.getKey(ench);
         if (id != null) {
            CompoundTag enchTag = new CompoundTag();
            enchTag.putString("id", id.toString());
            enchTag.putShort("lvl", (short)Math.min(32767, Math.max(0, lvl)));
            list.add(enchTag);
         }
      }

      if (list.isEmpty()) {
         tag.remove(key);
      } else {
         tag.put(key, list);
      }
   }
}
