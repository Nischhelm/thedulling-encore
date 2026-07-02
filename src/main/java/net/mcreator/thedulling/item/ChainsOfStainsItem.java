package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import net.mcreator.thedulling.entity.StainChainEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class ChainsOfStainsItem extends Item {
   public ChainsOfStainsItem() {
      super(new Properties().durability(2750).fireResistant().rarity(Rarity.EPIC));
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot equipmentSlot) {
      if (equipmentSlot == EquipmentSlot.MAINHAND) {
         Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
         builder.putAll(super.getDefaultAttributeModifiers(equipmentSlot));
         builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Item modifier", 2.0, Operation.ADDITION));
         builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Item modifier", -2.4, Operation.ADDITION));
         return builder.build();
      } else {
         return super.getDefaultAttributeModifiers(equipmentSlot);
      }
   }

   public int getUseDuration(ItemStack stack) {
      return 72000;
   }

   public UseAnim getUseAnimation(ItemStack stack) {
      return UseAnim.BOW;
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      player.startUsingItem(hand);
      if (!level.isClientSide && level instanceof ServerLevel sLevel) {
         Vec3 chest = new Vec3(player.getX(), player.getY() + (double)player.getBbHeight() * 0.75, player.getZ());
         Vec3 start = chest.add(player.getLookAngle().scale(0.6));
         StainChainEntity chain = new StainChainEntity((EntityType<? extends StainChainEntity>)ThedullingModEntities.STAIN_CHAIN.get(), sLevel);
         chain.setPos(start.x, start.y, start.z);
         chain.initFromShooter(player);
         sLevel.addFreshEntity(chain);
         player.getPersistentData().putLong("thedulling_chain_last_spawn", sLevel.getGameTime());
      }

      return InteractionResultHolder.consume(stack);
   }

   public void releaseUsing(ItemStack stack, Level level, LivingEntity living, int timeLeft) {
      if (!level.isClientSide && living instanceof Player p) {
         p.getPersistentData().putBoolean("thedulling_chain_pending_spawn", false);
      }

      super.releaseUsing(stack, level, living, timeLeft);
   }

   public boolean isEnchantable(ItemStack stack) {
      return true;
   }

   public int getEnchantmentValue() {
      return 15;
   }

   public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment ench) {
      return ench == Enchantments.UNBREAKING || ench == Enchantments.MENDING || super.canApplyAtEnchantingTable(stack, ench);
   }

   public void onUseTick(Level level, LivingEntity living, ItemStack stack, int remainingUseDuration) {
      if (!level.isClientSide) {
         if (living instanceof Player player) {
            if (level instanceof ServerLevel sLevel) {
               CompoundTag pData = player.getPersistentData();
               if (pData.getBoolean("thedulling_chain_pending_spawn")) {
                  long now = sLevel.getGameTime();
                  long last = pData.getLong("thedulling_chain_last_spawn");
                  int min = 2;
                  if (now - last >= (long)min) {
                     pData.putLong("thedulling_chain_last_spawn", now);
                     pData.putBoolean("thedulling_chain_pending_spawn", false);
                     Vec3 chest = new Vec3(player.getX(), player.getY() + (double)player.getBbHeight() * 0.75, player.getZ());
                     Vec3 start = chest.add(player.getLookAngle().scale(0.6));
                     StainChainEntity chain = new StainChainEntity((EntityType<? extends StainChainEntity>)ThedullingModEntities.STAIN_CHAIN.get(), sLevel);
                     chain.setPos(start.x, start.y, start.z);
                     chain.initFromShooter(player);
                     sLevel.addFreshEntity(chain);
                  }
               }
            }
         }
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.chains_of_stains.description_0"));
   }

   public boolean hurtEnemy(ItemStack itemstack, LivingEntity entity, LivingEntity sourceentity) {
      itemstack.hurtAndBreak(1, entity, i -> i.broadcastBreakEvent(EquipmentSlot.MAINHAND));
      return true;
   }
}
