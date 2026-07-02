package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.system.JusticeSlashManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;

public class JusticeItem extends SwordItem {
   private static final double BONUS_BLOCK_REACH = 4.5;
   private static final double BONUS_ENTITY_REACH = 3.0;
   private static final UUID UUID_BLOCK_MAIN = UUID.fromString("8b3d3f7e-2ef1-4b4d-9c3b-4f6c6c1f4a11");
   private static final UUID UUID_ENTITY_MAIN = UUID.fromString("f4d8f0aa-4b9a-4a1f-90e4-8b6f6c6c1f4a");
   private static final UUID UUID_BLOCK_OFF = UUID.fromString("5a9e3a13-5b1c-4b1b-8b76-1f2c6c6c1f4a");
   private static final UUID UUID_ENTITY_OFF = UUID.fromString("2b2f61a7-6bb8-4a02-8e9f-3a4c6c6c1f4a");

   public JusticeItem() {
      super(new Tier() {
         public int getUses() {
            return 0;
         }

         public float getSpeed() {
            return 0.0F;
         }

         public float getAttackDamageBonus() {
            return 16.0F;
         }

         public int getLevel() {
            return 4;
         }

         public int getEnchantmentValue() {
            return 15;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of();
         }
      }, 3, -2.5F, new Properties().fireResistant());
   }

   public boolean onEntitySwing(ItemStack stack, LivingEntity entity) {
      if (!entity.level().isClientSide && entity.level() instanceof ServerLevel sl) {
         JusticeSlashManager.tryStartWave(sl, entity);
      }

      return super.onEntitySwing(stack, entity);
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      Multimap<Attribute, AttributeModifier> base = super.getDefaultAttributeModifiers(slot);
      if (slot != EquipmentSlot.MAINHAND && slot != EquipmentSlot.OFFHAND) {
         return base;
      } else {
         Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
         b.putAll(base);
         UUID blockId = slot == EquipmentSlot.MAINHAND ? UUID_BLOCK_MAIN : UUID_BLOCK_OFF;
         UUID entityId = slot == EquipmentSlot.MAINHAND ? UUID_ENTITY_MAIN : UUID_ENTITY_OFF;
         b.put((Attribute)ForgeMod.BLOCK_REACH.get(), new AttributeModifier(blockId, "Justice block reach", 4.5, Operation.ADDITION));
         b.put((Attribute)ForgeMod.ENTITY_REACH.get(), new AttributeModifier(entityId, "Justice entity reach", 3.0, Operation.ADDITION));
         return b.build();
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.justice.description_0"));
   }
}
