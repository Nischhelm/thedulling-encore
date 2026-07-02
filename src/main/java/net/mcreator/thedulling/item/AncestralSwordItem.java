package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.event.RootSpikeScheduler;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;

public class AncestralSwordItem extends SwordItem {
   private static final UUID BLOCK_REACH_UUID = UUID.fromString("c1b91a6d-8b9e-4d6c-9e8b-6f2dc3d6c101");
   private static final UUID ENTITY_REACH_UUID = UUID.fromString("d2c02b7e-9cad-4f7d-a9fc-7a3ed4e7d202");
   private final Multimap<Attribute, AttributeModifier> ancestralSwordModifiers;

   public AncestralSwordItem() {
      super(new Tier() {
         public int getUses() {
            return 3041;
         }

         public float getSpeed() {
            return 4.0F;
         }

         public float getAttackDamageBonus() {
            return 2.0F;
         }

         public int getLevel() {
            return 4;
         }

         public int getEnchantmentValue() {
            return 15;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.CATALYST.get())});
         }
      }, 7, -3.1F, new Properties());
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND));
      builder.put((Attribute)ForgeMod.BLOCK_REACH.get(), new AttributeModifier(BLOCK_REACH_UUID, "Ancestral sword block reach", 0.4, Operation.MULTIPLY_TOTAL));
      builder.put(
         (Attribute)ForgeMod.ENTITY_REACH.get(), new AttributeModifier(ENTITY_REACH_UUID, "Ancestral sword entity reach", 0.4, Operation.MULTIPLY_TOTAL)
      );
      this.ancestralSwordModifiers = builder.build();
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      return slot == EquipmentSlot.MAINHAND ? this.ancestralSwordModifiers : super.getDefaultAttributeModifiers(slot);
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.ancestral_sword.description_0"));
   }

   public boolean hurtEnemy(ItemStack itemstack, LivingEntity target, LivingEntity attacker) {
      boolean result = super.hurtEnemy(itemstack, target, attacker);
      if (attacker.level() instanceof ServerLevel serverLevel) {
         BlockPos groundPos = BlockPos.containing(target.getX(), target.getBoundingBox().minY - 0.2, target.getZ());
         RootSpikeScheduler.queue(serverLevel, target.getX(), groundPos.getY(), target.getZ(), attacker, 10);
      }

      return result;
   }
}
