package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.ForgeRegistries;

public abstract class ImperialArmorItem extends ArmorItem {
   private static final String IMPERIAL_EMERALD_MANA_NEXT_TAG = "thedulling_imperial_mana_next";
   private static final UUID[] MANA_BONUS_UUIDS = new UUID[]{
      UUID.fromString("06fdc555-f667-4b04-b940-7951f6127f10"),
      UUID.fromString("e07c5288-a4e2-4e04-a7d0-fd2f9a27ad50"),
      UUID.fromString("d9c49e73-7981-4f4c-95f9-94b5b8f726f8"),
      UUID.fromString("2d6f52f0-f3ce-47aa-b2ae-8a5ea704c7f8")
   };
   private final Type imperialType;

   public ImperialArmorItem(Type type, Properties properties) {
      super(new ArmorMaterial() {
         public int getDurabilityForType(Type type) {
            return new int[]{13, 15, 16, 11}[type.getSlot().getIndex()] * 14;
         }

         public int getDefenseForType(Type type) {
            return new int[]{2, 5, 6, 2}[type.getSlot().getIndex()];
         }

         public int getEnchantmentValue() {
            return 25;
         }

         public SoundEvent getEquipSound() {
            return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "item.armor.equip_gold"));
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack(Blocks.GOLD_BLOCK)});
         }

         public String getName() {
            return "imperial_armor";
         }

         public float getToughness() {
            return 0.0F;
         }

         public float getKnockbackResistance() {
            return 0.0F;
         }
      }, type, properties);
      this.imperialType = type;
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getDefaultAttributeModifiers(slot));
      if (slot == this.imperialType.getSlot()) {
         builder.put(
            (Attribute)ThedullingModAttributes.MANA.get(),
            new AttributeModifier(MANA_BONUS_UUIDS[slot.getIndex()], "Imperial armor mana bonus", 1.0, Operation.ADDITION)
         );
      }

      return builder.build();
   }

   public static int getImperialPieces(Player player) {
      int pieces = 0;
      if (player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof ImperialArmorItem) {
         pieces++;
      }

      if (player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ImperialArmorItem) {
         pieces++;
      }

      if (player.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof ImperialArmorItem) {
         pieces++;
      }

      if (player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof ImperialArmorItem) {
         pieces++;
      }

      return pieces;
   }

   public static boolean isWearingFullSet(Player player) {
      return getImperialPieces(player) == 4;
   }

   private static int countEmeralds(Player player) {
      int total = 0;
      Inventory inv = player.getInventory();

      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack stack = inv.getItem(i);
         if (stack.is(Items.EMERALD)) {
            total += stack.getCount();
         }
      }

      return total;
   }

   private static boolean removeEmeralds(Player player, int amount) {
      if (countEmeralds(player) < amount) {
         return false;
      } else {
         Inventory inv = player.getInventory();
         int remaining = amount;

         for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.is(Items.EMERALD)) {
               int taken = Math.min(remaining, stack.getCount());
               stack.shrink(taken);
               if (stack.isEmpty()) {
                  inv.setItem(i, ItemStack.EMPTY);
               }

               remaining -= taken;
               if (remaining <= 0) {
                  inv.setChanged();
                  return true;
               }
            }
         }

         inv.setChanged();
         return false;
      }
   }

   private static void tryImperialManaRegen(Level level, Player player) {
      if (!level.isClientSide()) {
         if (player instanceof ServerPlayer serverPlayer) {
            if (isWearingFullSet(player)) {
               int currentMana = ManaPlayerData.getCurrentMana(player);
               int maxMana = ManaPlayerData.getMaxMana(player);
               if (maxMana > 0 && currentMana < maxMana) {
                  if (countEmeralds(player) >= 4) {
                     long now = level.getGameTime();
                     long nextReady = player.getPersistentData().getLong("thedulling_imperial_mana_next");
                     if (now >= nextReady) {
                        if (removeEmeralds(player, 4)) {
                           ManaPlayerData.giveMana(player, 1);
                           player.getPersistentData().putLong("thedulling_imperial_mana_next", now + 25L + (long)level.random.nextInt(21));
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static class Boots extends ImperialArmorItem {
      public Boots() {
         super(Type.BOOTS, new Properties());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.imperial_armor_boots.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/imperial_layer_1.png";
      }

      public boolean makesPiglinsNeutral(ItemStack itemstack, LivingEntity entity) {
         return true;
      }
   }

   public static class Chestplate extends ImperialArmorItem {
      public Chestplate() {
         super(Type.CHESTPLATE, new Properties());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.imperial_armor_chestplate.description_0"));
      }

      public void onArmorTick(ItemStack itemstack, Level world, Player entity) {
         super.onArmorTick(itemstack, world, entity);
         ImperialArmorItem.tryImperialManaRegen(world, entity);
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/imperial_layer_1.png";
      }

      public boolean makesPiglinsNeutral(ItemStack itemstack, LivingEntity entity) {
         return true;
      }
   }

   public static class Helmet extends ImperialArmorItem {
      public Helmet() {
         super(Type.HELMET, new Properties());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.imperial_armor_helmet.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/imperial_layer_1.png";
      }

      public boolean makesPiglinsNeutral(ItemStack itemstack, LivingEntity entity) {
         return true;
      }
   }

   public static class Leggings extends ImperialArmorItem {
      public Leggings() {
         super(Type.LEGGINGS, new Properties());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.imperial_armor_leggings.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/imperial_layer_2.png";
      }

      public boolean makesPiglinsNeutral(ItemStack itemstack, LivingEntity entity) {
         return true;
      }
   }
}
