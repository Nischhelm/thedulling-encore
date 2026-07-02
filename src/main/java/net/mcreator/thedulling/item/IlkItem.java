package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

public class IlkItem extends Item {
   private static final String TAG_ENTITY_ID = "IlkEntityId";
   private static final String TAG_ENTITY_NAME = "IlkEntityName";

   public IlkItem() {
      super(new Properties().stacksTo(1).rarity(Rarity.EPIC));
   }

   public static boolean hasStoredEntity(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         CompoundTag tag = stack.getTag();
         return tag != null && tag.contains("IlkEntityId");
      } else {
         return false;
      }
   }

   public static void setStoredEntity(ItemStack stack, LivingEntity entity) {
      if (stack != null && !stack.isEmpty() && entity != null) {
         ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
         if (key != null) {
            CompoundTag tag = stack.getOrCreateTag();
            tag.putString("IlkEntityId", key.toString());
            tag.putString("IlkEntityName", entity.getDisplayName().getString());
         }
      }
   }

   public static String getStoredEntityId(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         CompoundTag tag = stack.getTag();
         return tag == null ? "" : tag.getString("IlkEntityId");
      } else {
         return "";
      }
   }

   public static String getStoredEntityName(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         CompoundTag tag = stack.getTag();
         if (tag == null) {
            return "";
         } else {
            String stored = tag.getString("IlkEntityName");
            if (stored != null && !stored.isEmpty()) {
               return stored;
            } else {
               EntityType<?> type = getStoredEntityType(stack);
               return type != null ? type.getDescription().getString() : "";
            }
         }
      } else {
         return "";
      }
   }

   public static void setStoredEntityType(ItemStack stack, EntityType<?> type) {
      if (stack != null && !stack.isEmpty() && type != null) {
         ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(type);
         if (key != null) {
            CompoundTag tag = stack.getOrCreateTag();
            tag.putString("IlkEntityId", key.toString());
            tag.putString("IlkEntityName", type.getDescription().getString());
         }
      }
   }

   public static ItemStack createStoredIlk(EntityType<?> type) {
      if (type == null) {
         return ItemStack.EMPTY;
      } else {
         ItemStack stack = new ItemStack((ItemLike)ThedullingModItems.ILK.get());
         setStoredEntityType(stack, type);
         return stack;
      }
   }

   @Nullable
   public static EntityType<?> getStoredEntityType(ItemStack stack) {
      String id = getStoredEntityId(stack);
      return id.isEmpty() ? null : (EntityType)ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.fromNamespaceAndPath(id));
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(stack, level, list, flag);
      list.add(Component.literal("RMB a Display Cage to display the captured entity."));
      if (hasStoredEntity(stack)) {
         list.add(Component.literal("Captured: " + getStoredEntityName(stack)));
         list.add(Component.literal("Entity ID: " + getStoredEntityId(stack)));
      } else {
         list.add(Component.literal("Captured: none"));
      }
   }
}
