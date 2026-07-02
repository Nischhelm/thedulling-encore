package net.mcreator.thedulling.item;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

public class MorphingRodItem extends Item {
   private static final String TAG_MORPH_ENTITY_ID = "MorphEntityId";

   public MorphingRodItem() {
      super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.morphing_rod.description_0"));
      CompoundTag tag = itemstack.getTag();
      if (tag != null && tag.contains("MorphEntityId")) {
         list.add(Component.literal("§7Remembered: §f" + tag.getString("MorphEntityId")));
      } else {
         list.add(Component.literal("§7Remembered: §fNone"));
      }
   }

   public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
      if (!attacker.level().isClientSide) {
         ResourceLocation rl = EntityType.getKey(target.getType());
         if (rl != null) {
            CompoundTag tag = stack.getOrCreateTag();
            tag.putString("MorphEntityId", rl.toString());
         }
      }

      return super.hurtEnemy(stack, target, attacker);
   }

   public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
      Level level = entity.level();
      if (level.isClientSide) {
         return false;
      } else {
         CompoundTag tag = stack.getTag();
         if (tag != null && tag.contains("MorphEntityId")) {
            if (!entity.onGround() || entity.getAge() < 5) {
               return false;
            } else if (level instanceof ServerLevel serverLevel) {
               String idStr = tag.getString("MorphEntityId");
               if (idStr.isEmpty()) {
                  return false;
               } else {
                  ResourceLocation rl = ResourceLocation.fromNamespaceAndPath(idStr);
                  EntityType<?> type = (EntityType<?>)ForgeRegistries.ENTITY_TYPES.getValue(rl);
                  if (type == null) {
                     return false;
                  } else {
                     Entity newEntity = type.create(serverLevel);
                     if (newEntity != null) {
                        newEntity.moveTo(entity.getX(), entity.getY(), entity.getZ(), entity.getYRot(), entity.getXRot());
                        serverLevel.addFreshEntity(newEntity);
                        entity.discard();
                     }

                     return true;
                  }
               }
            } else {
               return false;
            }
         } else {
            return false;
         }
      }
   }
}
