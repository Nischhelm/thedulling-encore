package net.mcreator.thedulling.world;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber
public class BaneOfTheChurchEvents {
   private static final String DULL_SCOREBOARD_TAG = "minecraft:dull";
   private static final TagKey<EntityType<?>> DULL_ENTITY_TYPE_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      LivingEntity target = event.getEntity();
      boolean isDull = target.getTags().contains("minecraft:dull") || target.getType().is(DULL_ENTITY_TYPE_TAG);
      if (isDull) {
         Entity src = event.getSource().getEntity();
         Entity direct = event.getSource().getDirectEntity();
         if (src instanceof LivingEntity attacker) {
            if (direct == src) {
               ItemStack weapon = attacker.getMainHandItem();
               int lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.BANE_OF_THE_CHURCH.get(), weapon);
               if (lvl > 0) {
                  float amt = event.getAmount();
                  float mult = 1.0F + 0.15F * (float)lvl;
                  event.setAmount(amt * mult);
               }
            }
         }
      }
   }
}
