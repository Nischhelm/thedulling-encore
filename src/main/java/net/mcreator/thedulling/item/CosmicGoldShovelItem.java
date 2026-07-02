package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeMod;

public class CosmicGoldShovelItem extends ShovelItem {
   private static final UUID BLOCK_REACH_UUID = UUID.fromString("1f5b3d8a-2c1d-4b5a-9d2c-6d2c1a5b8f33");
   private static final TagKey<Block> DULLBLOCK_TAG = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("minecraft", "dullblock"));

   public CosmicGoldShovelItem() {
      super(new Tier() {
         public int getUses() {
            return 4320;
         }

         public float getSpeed() {
            return 16.0F;
         }

         public float getAttackDamageBonus() {
            return 6.0F;
         }

         public int getLevel() {
            return 4;
         }

         public int getEnchantmentValue() {
            return 33;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.COSMIC_GOLD_INGOT.get())});
         }
      }, 1.0F, -3.0F, new Properties().fireResistant());
   }

   public float getDestroySpeed(ItemStack stack, BlockState state) {
      float base = super.getDestroySpeed(stack, state);
      return state.is(DULLBLOCK_TAG) ? base * 2.0F : base;
   }

   public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player) {
      Level level = player.level();
      if (level.isClientSide) {
         return false;
      } else {
         BlockState state = level.getBlockState(pos);
         if (!state.is(Blocks.POWDER_SNOW)) {
            return false;
         } else {
            int y = pos.getY();

            for (int dx = -1; dx <= 1; dx++) {
               for (int dz = -1; dz <= 1; dz++) {
                  if (dx != 0 || dz != 0) {
                     BlockPos p = new BlockPos(pos.getX() + dx, y, pos.getZ() + dz);
                     BlockState s = level.getBlockState(p);
                     if (s.is(Blocks.POWDER_SNOW)) {
                        level.destroyBlock(p, true, player);
                     }
                  }
               }
            }

            return false;
         }
      }
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      Multimap<Attribute, AttributeModifier> original = super.getDefaultAttributeModifiers(slot);
      if (slot != EquipmentSlot.MAINHAND) {
         return original;
      } else {
         Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
         builder.putAll(original);
         builder.put((Attribute)ForgeMod.BLOCK_REACH.get(), new AttributeModifier(BLOCK_REACH_UUID, "Cosmic Gold block reach", 0.5, Operation.MULTIPLY_TOTAL));
         return builder.build();
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.literal("Imagine if a shovel had vein mining. If you crouch while digging, you wont have to imagine."));
      list.add(Component.literal("Also has the abilities of the Shadow and Sacred Shovels."));
   }
}
