package net.mcreator.thedulling.item;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

public abstract class EnlightenmentArmorItem extends ArmorItem {
   private static final String TAG_SEEN_BENEFICIAL = "EnlightenmentSeenBeneficial";

   public EnlightenmentArmorItem(Type type, Properties properties) {
      super(new ArmorMaterial() {
         public int getDurabilityForType(Type type) {
            return new int[]{13, 15, 16, 11}[type.getSlot().getIndex()] * 60;
         }

         public int getDefenseForType(Type type) {
            return new int[]{4, 10, 12, 4}[type.getSlot().getIndex()];
         }

         public int getEnchantmentValue() {
            return 25;
         }

         public SoundEvent getEquipSound() {
            return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "block.azalea_leaves.break"));
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.DULLSPORE.get())});
         }

         public String getName() {
            return "enlightenment_armor";
         }

         public float getToughness() {
            return 3.0F;
         }

         public float getKnockbackResistance() {
            return 0.3F;
         }
      }, type, properties);
   }

   private static Set<String> decodeEffectSet(String raw) {
      Set<String> out = new HashSet<>();
      if (raw != null && !raw.isEmpty()) {
         for (String part : raw.split(",")) {
            if (!part.isEmpty()) {
               out.add(part);
            }
         }

         return out;
      } else {
         return out;
      }
   }

   private static String encodeEffectSet(Set<String> set) {
      return String.join(",", set);
   }

   private static int amplifyDurationByHalf(int duration) {
      long boosted = Math.round((double)duration * 1.5);
      return (int)Math.min(2147483647L, Math.max((long)duration, boosted));
   }

   public static class Chestplate extends EnlightenmentArmorItem {
      public Chestplate() {
         super(Type.CHESTPLATE, new Properties().fireResistant());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.enlightenment_armor_chestplate.description_0"));
      }

      public void onArmorTick(ItemStack stack, Level level, Player player) {
         super.onArmorTick(stack, level, player);
         if (!level.isClientSide) {
            CompoundTag data = player.getPersistentData();
            Set<String> previousBeneficial = EnlightenmentArmorItem.decodeEffectSet(data.getString("EnlightenmentSeenBeneficial"));
            Set<String> currentBeneficial = new HashSet<>();

            for (MobEffectInstance inst : new HashSet<>(player.getActiveEffects())) {
               MobEffect effect = inst.getEffect();
               ResourceLocation id = ForgeRegistries.MOB_EFFECTS.getKey(effect);
               if (id != null) {
                  String key = id.toString();
                  if (effect.getCategory() == MobEffectCategory.HARMFUL) {
                     player.removeEffect(effect);
                  } else if (effect.getCategory() == MobEffectCategory.BENEFICIAL) {
                     currentBeneficial.add(key);
                     if (!previousBeneficial.contains(key)) {
                        player.addEffect(
                           new MobEffectInstance(
                              effect,
                              EnlightenmentArmorItem.amplifyDurationByHalf(inst.getDuration()),
                              inst.getAmplifier(),
                              inst.isAmbient(),
                              inst.isVisible(),
                              inst.showIcon()
                           )
                        );
                     }
                  }
               }
            }

            data.putString("EnlightenmentSeenBeneficial", EnlightenmentArmorItem.encodeEffectSet(currentBeneficial));
         }
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/enlightenmentrobe_layer_1.png";
      }
   }
}
