package net.mcreator.thedulling;

import java.util.EnumSet;
import net.mcreator.thedulling.entity.GorelickEntity;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

public class GorelickEatFoodGoal extends Goal {
   private final GorelickEntity mob;
   private static final int SLOT_MAINHAND = 0;
   private static final int FIRST_BACKPACK_SLOT = 6;
   private static final int LAST_BACKPACK_SLOT = 26;
   private int eatTicks = 0;
   private int eatDuration = 32;
   private int parkedMainhandSlot = -1;
   private boolean swapped = false;

   public GorelickEatFoodGoal(GorelickEntity mob) {
      this.mob = mob;
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }

   public boolean canUse() {
      if (this.mob.level().isClientSide) {
         return false;
      } else if (this.mob.isVehicle()) {
         return false;
      } else if (this.mob.getTarget() == null && !this.mob.isAggressive()) {
         if (this.mob.getHealth() >= this.mob.getMaxHealth() - 0.01F) {
            return false;
         } else {
            SimpleContainer inv = this.mob.gorelickInv();
            return isFood(inv.getItem(0)) ? true : findFoodSlotInBackpack(inv, -1) >= 0;
         }
      } else {
         return false;
      }
   }

   public void start() {
      this.mob.getNavigation().stop();
      this.mob.setEatingFood(true);
      this.eatTicks = 0;
      this.parkedMainhandSlot = -1;
      this.swapped = false;
      SimpleContainer inv = this.mob.gorelickInv();
      if (!isFood(inv.getItem(0))) {
         int foodSlot = findFoodSlotInBackpack(inv, -1);
         if (foodSlot >= 0) {
            ItemStack main = inv.getItem(0);
            ItemStack food = inv.getItem(foodSlot);
            inv.setItem(foodSlot, main);
            inv.setItem(0, food);
            this.parkedMainhandSlot = foodSlot;
            this.swapped = true;
            inv.setChanged();
         }
      }

      ItemStack nowFood = inv.getItem(0);
      this.eatDuration = Math.max(1, nowFood.getUseDuration());
   }

   public boolean canContinueToUse() {
      if (this.mob.level().isClientSide) {
         return false;
      } else if (this.mob.isVehicle()) {
         return false;
      } else if (this.mob.getTarget() == null && !this.mob.isAggressive()) {
         return this.mob.getHealth() >= this.mob.getMaxHealth() - 0.01F ? false : isFood(this.mob.gorelickInv().getItem(0));
      } else {
         return false;
      }
   }

   public void tick() {
      if (this.mob.getTarget() == null && !this.mob.isAggressive() && !this.mob.isVehicle()) {
         this.mob.getNavigation().stop();
         SimpleContainer inv = this.mob.gorelickInv();
         ItemStack food = inv.getItem(0);
         if (!isFood(food)) {
            this.stop();
         } else {
            if (this.eatTicks % 6 == 0) {
               this.mob.level().playSound(null, this.mob.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.9F, 1.0F);
            }

            if (this.mob.level() instanceof ServerLevel sl && this.eatTicks % 4 == 0) {
               sl.sendParticles(
                  new ItemParticleOption(ParticleTypes.ITEM, food.copy()),
                  this.mob.getX(),
                  this.mob.getY() + (double)this.mob.getBbHeight() * 0.75,
                  this.mob.getZ(),
                  6,
                  0.2,
                  0.15,
                  0.2,
                  0.02
               );
            }

            this.eatTicks++;
            if (this.eatTicks >= this.eatDuration) {
               FoodProperties props = food.getFoodProperties(this.mob);
               int nutrition = props != null ? props.getNutrition() : 0;
               if (nutrition > 0) {
                  this.mob.heal((float)nutrition);
               }

               ItemStack single = food.copy();
               single.setCount(1);
               ItemStack remainder = single.getItem().finishUsingItem(single, this.mob.level(), this.mob);
               food.shrink(1);
               if (remainder != null && !remainder.isEmpty()) {
                  this.mob.giveBackpackOrDrop(remainder);
               }

               this.mob.level().playSound(null, this.mob.blockPosition(), SoundEvents.PLAYER_BURP, SoundSource.NEUTRAL, 0.6F, 1.0F);
               inv.setChanged();
               this.eatTicks = 0;
               this.eatDuration = 32;
               if (this.mob.getHealth() >= this.mob.getMaxHealth() - 0.01F) {
                  this.stop();
               } else {
                  if (food.isEmpty()) {
                     inv.setItem(0, ItemStack.EMPTY);
                     int next = findFoodSlotInBackpack(inv, this.parkedMainhandSlot);
                     if (next >= 0) {
                        ItemStack nextFood = inv.getItem(next);
                        inv.setItem(next, ItemStack.EMPTY);
                        inv.setItem(0, nextFood);
                        inv.setChanged();
                        this.eatDuration = Math.max(1, nextFood.getUseDuration());
                     } else {
                        this.stop();
                     }
                  } else {
                     this.eatDuration = Math.max(1, food.getUseDuration());
                  }
               }
            }
         }
      } else {
         this.stop();
      }
   }

   public void stop() {
      if (!this.mob.level().isClientSide) {
         SimpleContainer inv = this.mob.gorelickInv();
         if (this.swapped && this.parkedMainhandSlot >= 6 && this.parkedMainhandSlot <= 26) {
            ItemStack mainNow = inv.getItem(0);
            ItemStack parked = inv.getItem(this.parkedMainhandSlot);
            inv.setItem(0, parked);
            inv.setItem(this.parkedMainhandSlot, mainNow);
            inv.setChanged();
         }
      }

      this.eatTicks = 0;
      this.eatDuration = 32;
      this.parkedMainhandSlot = -1;
      this.swapped = false;
      this.mob.setEatingFood(false);
   }

   private static boolean isFood(ItemStack stack) {
      return stack != null && !stack.isEmpty() && stack.getItem().isEdible();
   }

   private static int findFoodSlotInBackpack(SimpleContainer inv, int excludeSlot) {
      for (int i = 6; i <= 26; i++) {
         if (i != excludeSlot) {
            ItemStack s = inv.getItem(i);
            if (isFood(s)) {
               return i;
            }
         }
      }

      return -1;
   }
}
