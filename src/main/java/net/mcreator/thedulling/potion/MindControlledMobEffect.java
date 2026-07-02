package net.mcreator.thedulling.potion;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;

public class MindControlledMobEffect extends MobEffect {
   public MindControlledMobEffect() {
      super(MobEffectCategory.NEUTRAL, -16764058);
   }

   public List<ItemStack> getCurativeItems() {
      return new ArrayList<>();
   }

   public boolean isDurationEffectTick(int duration, int amplifier) {
      return true;
   }

   public void applyEffectTick(LivingEntity entity, int amplifier) {
      Level level = entity.level();
      if (!level.isClientSide) {
         ParticleOptions eye = (ParticleOptions)ThedullingModParticleTypes.RIPPLE.get();
         RandomSource r = entity.getRandom();
         double headY = entity.getY() + (double)entity.getBbHeight() + 0.05;
         double radius = 0.35;
         int count = 1 + Math.min(2, amplifier);

         for (int i = 0; i < count; i++) {
            double ox = (r.nextDouble() * 2.0 - 1.0) * radius;
            double oz = (r.nextDouble() * 2.0 - 1.0) * radius;
            double oy = r.nextDouble() * 0.25;
            ((ServerLevel)level).sendParticles(eye, entity.getX() + ox, headY + oy, entity.getZ() + oz, 1, 0.0, 0.0, 0.0, 0.0);
         }
      }
   }

   public void initializeClient(Consumer<IClientMobEffectExtensions> consumer) {
      consumer.accept(
         new IClientMobEffectExtensions() {
            public boolean isVisibleInInventory(MobEffectInstance effect) {
               return false;
            }

            public boolean renderInventoryText(
               MobEffectInstance instance, EffectRenderingInventoryScreen<?> screen, GuiGraphics guiGraphics, int x, int y, int blitOffset
            ) {
               return false;
            }

            public boolean isVisibleInGui(MobEffectInstance effect) {
               return false;
            }
         }
      );
   }
}
