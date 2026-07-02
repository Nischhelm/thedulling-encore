package net.mcreator.thedulling.potion;

import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.ManaPlayerData;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ManaRegenerationMobEffect extends MobEffect {
   public ManaRegenerationMobEffect() {
      super(MobEffectCategory.BENEFICIAL, -13421569);
   }

   public List<ItemStack> getCurativeItems() {
      ArrayList<ItemStack> cures = new ArrayList<>();
      cures.add(new ItemStack(Items.MILK_BUCKET));
      return cures;
   }

   public void applyEffectTick(LivingEntity entity, int amplifier) {
      if (entity instanceof Player player) {
         if (!player.level().isClientSide()) {
            int maxMana = ManaPlayerData.getMaxMana(player);
            if (maxMana > 0) {
               int currentMana = ManaPlayerData.getCurrentMana(player);
               if (currentMana < maxMana) {
                  ManaPlayerData.giveMana(player, 1);
               }
            }
         }
      }
   }

   public boolean isDurationEffectTick(int duration, int amplifier) {
      int interval = 50 >> amplifier;
      return interval > 0 ? duration % interval == 0 : true;
   }
}
