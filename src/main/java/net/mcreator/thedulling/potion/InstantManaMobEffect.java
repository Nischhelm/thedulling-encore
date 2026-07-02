package net.mcreator.thedulling.potion;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.mcreator.thedulling.ManaPlayerData;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class InstantManaMobEffect extends MobEffect {
   public InstantManaMobEffect() {
      super(MobEffectCategory.BENEFICIAL, -10066177);
   }

   public boolean isInstantenous() {
      return true;
   }

   public List<ItemStack> getCurativeItems() {
      ArrayList<ItemStack> cures = new ArrayList<>();
      cures.add(new ItemStack(Items.MILK_BUCKET));
      return cures;
   }

   private void restoreMana(LivingEntity entity, int amplifier, double scale) {
      if (entity instanceof Player player) {
         if (!player.level().isClientSide()) {
            int maxMana = ManaPlayerData.getMaxMana(player);
            if (maxMana > 0) {
               int amount = (int)Math.round(scale * (double)(4 << amplifier));
               if (amount > 0) {
                  ManaPlayerData.giveMana(player, amount);
               }
            }
         }
      }
   }

   public void applyEffectTick(LivingEntity entity, int amplifier) {
      this.restoreMana(entity, amplifier, 1.0);
   }

   public void applyInstantenousEffect(@Nullable Entity source, @Nullable Entity indirectSource, LivingEntity entity, int amplifier, double health) {
      this.restoreMana(entity, amplifier, health);
   }

   public boolean isDurationEffectTick(int duration, int amplifier) {
      return duration >= 1;
   }
}
