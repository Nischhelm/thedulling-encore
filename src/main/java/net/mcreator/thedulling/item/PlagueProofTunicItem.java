package net.mcreator.thedulling.item;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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

public abstract class PlagueProofTunicItem extends ArmorItem {
   private static final String TAG_LAST_TUNIC_TICK = "PlagueProofTunicLastTick";
   private static final String TAG_SEEN_HARMFUL = "PlagueProofTunicSeenHarmful";
   private static final int RESISTANCE_DURATION = 300;
   private static final int RESISTANCE_AMPLIFIER = 1;

   public PlagueProofTunicItem(Type type, Properties properties) {
      super(new ArmorMaterial() {
         public int getDurabilityForType(Type type) {
            return new int[]{13, 15, 16, 11}[type.getSlot().getIndex()] * 21;
         }

         public int getDefenseForType(Type type) {
            return new int[]{2, 5, 5, 2}[type.getSlot().getIndex()];
         }

         public int getEnchantmentValue() {
            return 15;
         }

         public SoundEvent getEquipSound() {
            return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft","item.armor.equip_leather"));
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.PLAGUE_SAMPLE.get())});
         }

         public String getName() {
            return "plague_proof_tunic";
         }

         public float getToughness() {
            return 0.0F;
         }

         public float getKnockbackResistance() {
            return 0.0F;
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

   public static class Chestplate extends PlagueProofTunicItem {
      public Chestplate() {
         super(Type.CHESTPLATE, new Properties());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.plague_proof_tunic_chestplate.description_0"));
      }

      public void onArmorTick(ItemStack stack, Level level, Player player) {
         super.onArmorTick(stack, level, player);
         if (!level.isClientSide) {
            CompoundTag data = player.getPersistentData();
            long lastTick = data.getLong("PlagueProofTunicLastTick");
            Set<String> previousHarmful = (Set<String>)(lastTick == (long)player.tickCount - 1L
               ? PlagueProofTunicItem.decodeEffectSet(data.getString("PlagueProofTunicSeenHarmful"))
               : new HashSet<>());
            Set<String> currentHarmful = new HashSet<>();
            boolean receivedNewHarmful = false;

            for (MobEffectInstance inst : new HashSet<>(player.getActiveEffects())) {
               MobEffect effect = inst.getEffect();
               ResourceLocation id = ForgeRegistries.MOB_EFFECTS.getKey(effect);
               if (id != null) {
                  String key = id.toString();
                  boolean immuneEffect = effect == ThedullingModMobEffects.VIRAL_PLAGUE.get() || effect == MobEffects.POISON || effect == MobEffects.CONFUSION;
                  if (effect.getCategory() == MobEffectCategory.HARMFUL) {
                     currentHarmful.add(key);
                     if (!previousHarmful.contains(key)) {
                        receivedNewHarmful = true;
                     }
                  }

                  if (immuneEffect) {
                     player.removeEffect(effect);
                  }
               }
            }

            if (receivedNewHarmful) {
               MobEffectInstance existing = player.getEffect(MobEffects.DAMAGE_RESISTANCE);
               if (existing == null || existing.getAmplifier() < 1 || existing.getAmplifier() == 1 && existing.getDuration() < 300) {
                  player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 1, false, true, true));
               }
            }

            data.putLong("PlagueProofTunicLastTick", (long)player.tickCount);
            data.putString("PlagueProofTunicSeenHarmful", PlagueProofTunicItem.encodeEffectSet(currentHarmful));
         }
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/plaguetunic_layer_1.png";
      }
   }
}
