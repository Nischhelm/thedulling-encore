package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public class GiantsbaneItem extends AxeItem {
   public GiantsbaneItem() {
      super(new Tier() {
         public int getUses() {
            return 3420;
         }

         public float getSpeed() {
            return 13.0F;
         }

         public float getAttackDamageBonus() {
            return 8.0F;
         }

         public int getLevel() {
            return 4;
         }

         public int getEnchantmentValue() {
            return 2;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.PLANGENT_SHARD.get())});
         }
      }, 1.0F, -2.7F, new Properties().fireResistant());
   }

   public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
      boolean result = super.hurtEnemy(stack, target, attacker);
      if (!attacker.level().isClientSide && attacker instanceof Player player) {
         float playerMaxHp = player.getMaxHealth();
         float threshold = playerMaxHp * 3.0F;
         float targetCurrentHp = target.getHealth();
         if (targetCurrentHp > threshold) {
            AttributeInstance atkAttr = player.getAttribute(Attributes.ATTACK_DAMAGE);
            if (atkAttr != null) {
               float extraDamage = (float)atkAttr.getValue();
               target.hurt(player.damageSources().playerAttack(player), extraDamage);
               if (attacker.level() instanceof ServerLevel serverLevel) {
                  double x = target.getX();
                  double y = target.getY() + (double)target.getBbHeight() * 0.5;
                  double z = target.getZ();
                  serverLevel.playSound(null, x, y, z, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
                  serverLevel.sendParticles(ParticleTypes.ENCHANT, x, y, z, 20, 0.5, 0.5, 0.5, 0.2);
               }
            }
         }
      }

      return result;
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.giantsbane.description_0"));
   }
}
