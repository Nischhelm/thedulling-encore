package net.mcreator.thedulling.item;

import com.google.common.collect.Multimap;
import java.util.List;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

public class VerglasteelAxeItem extends AxeItem {
   public VerglasteelAxeItem() {
      super(new Tier() {
         public int getUses() {
            return 2441;
         }

         public float getSpeed() {
            return 10.0F;
         }

         public float getAttackDamageBonus() {
            return 9.0F;
         }

         public int getLevel() {
            return 4;
         }

         public int getEnchantmentValue() {
            return 16;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.VERGLASTEEL_INGOT.get())});
         }
      }, 1.0F, -2.9F, new Properties().fireResistant());
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.verglasteel_axe.description_0"));
   }

   @EventBusSubscriber(
      modid = "thedulling",
      bus = Bus.FORGE
   )
   public static class FrozenAxeDamageBoost {
      @SubscribeEvent
      public static void onLivingHurt(LivingHurtEvent event) {
         if (!event.isCanceled()) {
            if (!(event.getAmount() <= 0.0F)) {
               if (event.getEntity() != null && !event.getEntity().level().isClientSide) {
                  if (event.getSource().getEntity() instanceof Player player) {
                     if (event.getSource().getDirectEntity() == player) {
                        if (player.getTicksFrozen() >= player.getTicksRequiredToFreeze()) {
                           ItemStack held = player.getMainHandItem();
                           if (!held.isEmpty() && held.getItem() instanceof VerglasteelAxeItem) {
                              float weaponBonus = 0.0F;
                              Multimap<Attribute, AttributeModifier> mods = held.getAttributeModifiers(EquipmentSlot.MAINHAND);

                              for (AttributeModifier m : mods.get(Attributes.ATTACK_DAMAGE)) {
                                 if (m.getOperation() == Operation.ADDITION) {
                                    weaponBonus += (float)m.getAmount();
                                 }
                              }

                              if (!(weaponBonus <= 0.0F)) {
                                 float extra = weaponBonus * 0.5F;
                                 event.setAmount(event.getAmount() + extra);
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
