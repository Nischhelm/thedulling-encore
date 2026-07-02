package net.mcreator.thedulling.item;

import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public class BloodletterItem extends SwordItem {
   private static final String NBT_BUFF_TICKS = "BloodletterKillBuffTicks";
   private static final int BUFF_DURATION_TICKS = 80;
   private static final UUID BLOODLETTER_ATTACK_SPEED_UUID = UUID.fromString("b9f2f6c3-2a9a-4b3d-9f0d-0b1c2a3d4e5f");

   public BloodletterItem() {
      super(new Tier() {
         public int getUses() {
            return 2007;
         }

         public float getSpeed() {
            return 4.0F;
         }

         public float getAttackDamageBonus() {
            return 3.0F;
         }

         public int getLevel() {
            return 0;
         }

         public int getEnchantmentValue() {
            return 9;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.STARSTRICKEN_FLESH.get())});
         }
      }, 3, -2.4F, new Properties());
   }

   public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
      super.inventoryTick(stack, level, entity, slot, selected);
      if (!level.isClientSide) {
         if (entity instanceof LivingEntity living) {
            CompoundTag tag = stack.getOrCreateTag();
            int ticks = tag.getInt("BloodletterKillBuffTicks");
            if (ticks > 0) {
               tag.putInt("BloodletterKillBuffTicks", --ticks);
            }

            AttributeInstance atkSpeed = living.getAttribute(Attributes.ATTACK_SPEED);
            if (atkSpeed != null) {
               AttributeModifier existing = atkSpeed.getModifier(BLOODLETTER_ATTACK_SPEED_UUID);
               if (ticks > 0 && selected) {
                  if (existing == null) {
                     atkSpeed.addTransientModifier(
                        new AttributeModifier(BLOODLETTER_ATTACK_SPEED_UUID, "Bloodletter kill frenzy", 1.0, Operation.MULTIPLY_TOTAL)
                     );
                  }
               } else if (existing != null) {
                  atkSpeed.removeModifier(existing);
               }
            }
         }
      }
   }

   public boolean hurtEnemy(ItemStack stack, LivingEntity victim, LivingEntity attacker) {
      boolean base = super.hurtEnemy(stack, victim, attacker);
      Level level = attacker.level();
      if (level.isClientSide) {
         return base;
      } else {
         if (attacker instanceof Player player && victim.isDeadOrDying()) {
            CompoundTag tag = stack.getOrCreateTag();
            int ticks = tag.getInt("BloodletterKillBuffTicks");
            if (ticks <= 0) {
               tag.putInt("BloodletterKillBuffTicks", 80);
            }
         }

         return base;
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.bloodletter.description_0"));
   }
}
