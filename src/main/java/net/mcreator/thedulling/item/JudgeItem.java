package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.world.RodOfEarthWaveManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

public abstract class JudgeItem extends ArmorItem {
   public JudgeItem(Type type, Properties properties) {
      super(new ArmorMaterial() {
         public int getDurabilityForType(Type type) {
            return new int[]{13, 15, 16, 11}[type.getSlot().getIndex()] * 60;
         }

         public int getDefenseForType(Type type) {
            return new int[]{4, 5, 6, 2}[type.getSlot().getIndex()];
         }

         public int getEnchantmentValue() {
            return 12;
         }

         public SoundEvent getEquipSound() {
            return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "item.armor.equip_diamond"));
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.JUDGEMENT_CORE.get())});
         }

         public String getName() {
            return "judge";
         }

         public float getToughness() {
            return 3.0F;
         }

         public float getKnockbackResistance() {
            return 0.0F;
         }
      }, type, properties);
   }

   public static class Boots extends JudgeItem {
      public Boots() {
         super(Type.BOOTS, new Properties());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.judge_boots.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/megadullplate_layer_1.png";
      }
   }

   @EventBusSubscriber(
      modid = "thedulling"
   )
   public static class JudgeBootEvents {
      private static boolean wearingJudgementBoots(LivingEntity e) {
         ItemStack feet = e.getItemBySlot(EquipmentSlot.FEET);
         return !feet.isEmpty() && feet.getItem() == ThedullingModItems.JUDGE_BOOTS.get();
      }

      @SubscribeEvent
      public static void onLivingFall(LivingFallEvent event) {
         LivingEntity living = event.getEntity();
         if (wearingJudgementBoots(living)) {
            event.setDamageMultiplier(0.0F);
            if (living instanceof ServerPlayer sp) {
               if (sp.level() instanceof ServerLevel sl) {
                  if (event.getDistance() > 5.0F) {
                     BlockPos origin = sp.getOnPos();
                     sl.playSound(null, origin, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0F, 1.0F);
                     RodOfEarthWaveManager.start(sl, sp, origin);
                  }
               }
            }
         }
      }
   }
}
