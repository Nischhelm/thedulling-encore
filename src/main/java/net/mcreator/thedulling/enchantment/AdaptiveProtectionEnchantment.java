package net.mcreator.thedulling.enchantment;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.Enchantment.Rarity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

public class AdaptiveProtectionEnchantment extends Enchantment {
   private static final EnchantmentCategory ENCHANTMENT_CATEGORY = EnchantmentCategory.create(
      "thedulling_adaptive_protection", item -> Enchantments.ALL_DAMAGE_PROTECTION.canEnchant(new ItemStack(item))
   );

   public AdaptiveProtectionEnchantment() {
      super(Rarity.VERY_RARE, ENCHANTMENT_CATEGORY, EquipmentSlot.values());
   }

   public int getMaxLevel() {
      return 1;
   }

   public int getMinCost(int level) {
      return 1 + level * 10;
   }

   public int getMaxCost(int level) {
      return 6 + level * 10;
   }

   protected boolean checkCompatibility(Enchantment enchantment) {
      return super.checkCompatibility(enchantment)
         && !List.of(Enchantments.ALL_DAMAGE_PROTECTION, Enchantments.FIRE_PROTECTION, Enchantments.BLAST_PROTECTION, Enchantments.PROJECTILE_PROTECTION)
            .contains(enchantment);
   }

   public boolean isDiscoverable() {
      return false;
   }

   public boolean isTradeable() {
      return false;
   }

   @EventBusSubscriber
   public static class Events {
      private static final String KEY_ADAPTED_TYPE = "thedulling_adaptprot_adapted";
      private static final String KEY_STREAK_TYPE = "thedulling_adaptprot_streakType";
      private static final String KEY_STREAK_COUNT = "thedulling_adaptprot_streakCount";
      private static final TagKey MAGIC_TAG = resolveDamageTypeTag("IS_MAGIC");

      @SubscribeEvent
      public static void onLivingDamage(LivingDamageEvent event) {
         if (event.getEntity() != null) {
            if (!event.getEntity().level().isClientSide()) {
               LivingEntity wearer = event.getEntity();
               DamageSource src = event.getSource();
               if (src != null) {
                  int pieces = countPieces(wearer);
                  if (pieces <= 0) {
                     wearer.getPersistentData().remove("thedulling_adaptprot_adapted");
                     wearer.getPersistentData().remove("thedulling_adaptprot_streakType");
                     wearer.getPersistentData().remove("thedulling_adaptprot_streakCount");
                  } else {
                     float amount = event.getAmount();
                     if (!(amount <= 0.0F)) {
                        boolean magic = isMagicDamage(src);
                        int protPoints = Math.min(20, pieces * 5);
                        float protMultiplier = 1.0F - (float)protPoints / 25.0F;
                        amount *= protMultiplier;
                        String typeKey = getDamageTypeKey(src);
                        String adapted = wearer.getPersistentData().getString("thedulling_adaptprot_adapted");
                        boolean hasAdapted = adapted != null && !adapted.isEmpty();
                        if (!magic && hasAdapted && adapted.equals(typeKey)) {
                           amount *= 0.85F;
                           doDingAndParticles(wearer);
                           wearer.getPersistentData().putString("thedulling_adaptprot_streakType", "");
                           wearer.getPersistentData().putInt("thedulling_adaptprot_streakCount", 0);
                        }

                        event.setAmount(amount);
                        if (!magic) {
                           String streakType = wearer.getPersistentData().getString("thedulling_adaptprot_streakType");
                           int streak = wearer.getPersistentData().getInt("thedulling_adaptprot_streakCount");
                           if (streakType == null) {
                              streakType = "";
                           }

                           if (!hasAdapted || adapted.isEmpty()) {
                              int threshold = Math.max(1, 5 - pieces);
                              if (typeKey.equals(streakType)) {
                                 streak++;
                              } else {
                                 streakType = typeKey;
                                 streak = 1;
                              }

                              if (streak >= threshold) {
                                 setAdapted(wearer, typeKey);
                                 wearer.getPersistentData().putString("thedulling_adaptprot_streakType", "");
                                 wearer.getPersistentData().putInt("thedulling_adaptprot_streakCount", 0);
                              } else {
                                 wearer.getPersistentData().putString("thedulling_adaptprot_streakType", streakType);
                                 wearer.getPersistentData().putInt("thedulling_adaptprot_streakCount", streak);
                              }
                           } else if (typeKey.equals(adapted)) {
                              wearer.getPersistentData().putString("thedulling_adaptprot_streakType", "");
                              wearer.getPersistentData().putInt("thedulling_adaptprot_streakCount", 0);
                           } else {
                              if (typeKey.equals(streakType)) {
                                 streak++;
                              } else {
                                 streakType = typeKey;
                                 streak = 1;
                              }

                              if (streak >= 4) {
                                 setAdapted(wearer, typeKey);
                                 wearer.getPersistentData().putString("thedulling_adaptprot_streakType", "");
                                 wearer.getPersistentData().putInt("thedulling_adaptprot_streakCount", 0);
                              } else {
                                 wearer.getPersistentData().putString("thedulling_adaptprot_streakType", streakType);
                                 wearer.getPersistentData().putInt("thedulling_adaptprot_streakCount", streak);
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      private static int countPieces(LivingEntity wearer) {
         int count = 0;

         for (ItemStack armor : wearer.getArmorSlots()) {
            if (!armor.isEmpty()) {
               int lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.ADAPTIVE_PROTECTION.get(), armor);
               if (lvl > 0) {
                  count++;
               }
            }
         }

         return count;
      }

      private static void setAdapted(LivingEntity wearer, String typeKey) {
         wearer.getPersistentData().putString("thedulling_adaptprot_adapted", typeKey);
         if (wearer instanceof ServerPlayer sp) {
            String pretty = prettify(typeKey);
            sp.displayClientMessage(
               Component.literal("Adaptive Protection attunes to ")
                  .withStyle(ChatFormatting.GRAY)
                  .append(Component.literal(pretty).withStyle(ChatFormatting.RED))
                  .append(Component.literal(".").withStyle(ChatFormatting.GRAY)),
               false
            );
         }
      }

      private static void doDingAndParticles(LivingEntity wearer) {
         if (wearer instanceof ServerPlayer sp) {
            sp.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.45F, 1.75F);
         } else {
            wearer.level().playSound(null, wearer.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.35F, 1.75F);
         }

         if (wearer.level() instanceof ServerLevel sl) {
            double x = wearer.getX();
            double y = wearer.getY() + (double)wearer.getBbHeight() * 0.65;
            double z = wearer.getZ();
            sl.sendParticles(DustParticleOptions.REDSTONE, x, y, z, 10, 0.25, 0.12, 0.25, 0.0);
         }
      }

      private static String getDamageTypeKey(DamageSource src) {
         try {
            Method mTypeHolder = findMethod(src.getClass(), "typeHolder");
            if (mTypeHolder == null) {
               mTypeHolder = findMethod(src.getClass(), "getTypeHolder");
            }

            if (mTypeHolder != null) {
               Object holder = mTypeHolder.invoke(src);
               if (holder != null) {
                  Method mUnwrap = findMethod(holder.getClass(), "unwrapKey");
                  if (mUnwrap != null && mUnwrap.invoke(holder) instanceof Optional<?> o && o.isPresent()) {
                     Object rk = o.get();
                     Method mLoc = findMethod(rk.getClass(), "location");
                     if (mLoc != null) {
                        Object rl = mLoc.invoke(rk);
                        if (rl != null) {
                           return rl.toString();
                        }
                     }
                  }
               }
            }
         } catch (Throwable var11) {
         }

         String s = null;

         try {
            Method m = findMethod(src.getClass(), "getMsgId");
            if (m != null) {
               s = (String)m.invoke(src);
            }
         } catch (Throwable var10) {
         }

         if (s == null) {
            try {
               Method m = findMethod(src.getClass(), "getName");
               if (m != null) {
                  s = (String)m.invoke(src);
               }
            } catch (Throwable var9) {
            }
         }

         if (s == null || s.isEmpty()) {
            s = "unknown";
         }

         if (!s.contains(":")) {
            s = "minecraft:" + s;
         }

         return s;
      }

      private static String prettify(String typeKey) {
         String s = typeKey;
         int idx = typeKey.indexOf(58);
         if (idx >= 0 && idx + 1 < typeKey.length()) {
            s = typeKey.substring(idx + 1);
         }

         s = s.replace('_', ' ');
         return s.isEmpty() ? "unknown" : Character.toUpperCase(s.charAt(0)) + s.substring(1);
      }

      private static boolean isMagicDamage(DamageSource src) {
         if (MAGIC_TAG != null) {
            try {
               Method isMethod = findMethod(src.getClass(), "is", TagKey.class);
               if (isMethod != null && isMethod.invoke(src, MAGIC_TAG) instanceof Boolean b) {
                  return b;
               }
            } catch (Throwable var4) {
            }
         }

         String key = getDamageTypeKey(src);
         return key.contains("magic");
      }

      private static TagKey resolveDamageTypeTag(String fieldName) {
         try {
            Class<?> c = Class.forName("net.minecraft.tags.DamageTypeTags");
            Field f = c.getDeclaredField(fieldName);
            f.setAccessible(true);
            Object v = f.get(null);
            if (v instanceof TagKey) {
               return (TagKey)v;
            }
         } catch (Throwable var5) {
         }

         return null;
      }

      private static Method findMethod(Class<?> c, String name, Class<?>... params) {
         try {
            return c.getMethod(name, params);
         } catch (Throwable var4) {
            return null;
         }
      }
   }
}
