package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.entity.TorturedSoulEntity;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.server.ServerLifecycleHooks;

public class StygianScytheItem extends SwordItem {
   private static final int BLINK_MAX_BLOCKS = 10;
   private static final double SAMPLE_STEP = 0.5;
   private static final double SLASH_RADIUS = 2.0;
   private static final int COOLDOWN_TICKS = 60;
   private static final int SLASH_DELAY_TICKS = 20;
   private static final double MIN_TRAVEL = 0.75;
   private static final double AABB_DEFLATE = 0.05;
   private static final double Y_EPSILON = 0.01;
   private static final int SOUL_COOLDOWN_TICKS = 5;
   private static final String NBT_NEXT_SOUL_TICK = "thedulling_stygian_next_soul";
   private static final float SOUL_SPEED = 0.35F;
   private static final float SOUL_FAN_YAW_DEG = 10.0F;
   private static final UUID MANA_COST_MODIFIER_UUID = UUID.fromString("2f2f4c82-7f1f-4b12-b7cb-b0b27c5f8d3e");
   private static final AttributeModifier MANA_COST_MODIFIER = new AttributeModifier(
      MANA_COST_MODIFIER_UUID, "Stygian Scythe mana cost", 4.0, Operation.ADDITION
   );

   public StygianScytheItem() {
      super(new Tier() {
         public int getUses() {
            return 4444;
         }

         public float getSpeed() {
            return 4.0F;
         }

         public float getAttackDamageBonus() {
            return 9.0F;
         }

         public int getLevel() {
            return 0;
         }

         public int getEnchantmentValue() {
            return 32;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.SHADOW_STEEL.get())});
         }
      }, 3, -2.6F, new Properties().fireResistant());
   }

   public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getAttributeModifiers(slot, stack));
      if (slot == EquipmentSlot.MAINHAND) {
         builder.put((Attribute)ThedullingModAttributes.MANA_COST.get(), MANA_COST_MODIFIER);
      }

      return builder.build();
   }

   private static int getCurrentManaCost(Player player) {
      double totalCost = Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get()));
      return Mth.ceil(totalCost);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (level.isClientSide) {
         player.swing(hand, true);
         return InteractionResultHolder.success(stack);
      } else {
         ServerLevel sl = (ServerLevel)level;
         if (!player.isShiftKeyDown()) {
            if (!tryFireSoulFan(sl, player, stack)) {
               return InteractionResultHolder.consume(stack);
            } else {
               player.swing(hand, true);
               return InteractionResultHolder.consume(stack);
            }
         } else if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.consume(stack);
         } else {
            Vec3 from = player.position();
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle();
            if (look.lengthSqr() < 1.0E-8) {
               player.swing(hand, true);
               return InteractionResultHolder.consume(stack);
            } else {
               double maxDist = 10.0;
               ClipContext ctx = new ClipContext(eye, eye.add(look.scale(maxDist)), Block.COLLIDER, Fluid.ANY, player);
               HitResult hit = sl.clip(ctx);
               if (hit.getType() == Type.BLOCK) {
                  double hitDist = eye.distanceTo(hit.getLocation());
                  maxDist = Math.max(0.0, hitDist - 0.35);
               }

               Vec3 best = null;

               for (double d = maxDist; d >= 0.75; d -= 0.5) {
                  Vec3 cand = from.add(look.scale(d));
                  Vec3 adjusted = adjustToClearance(sl, player, cand);
                  if (adjusted != null) {
                     best = adjusted;
                     break;
                  }
               }

               if (best == null) {
                  double[] tries = new double[]{2.0, 1.5, 1.0};

                  for (double dx : tries) {
                     Vec3 cand = from.add(look.scale(dx));
                     Vec3 adjusted = adjustToClearance(sl, player, cand);
                     if (adjusted != null) {
                        best = adjusted;
                        break;
                     }
                  }
               }

               if (best == null) {
                  player.swing(hand, true);
                  return InteractionResultHolder.consume(stack);
               } else {
                  List<Vec3> path = samplePath(from, best, 0.5);
                  spawnSmokeTrail(sl, player, path);
                  if (player instanceof ServerPlayer sp) {
                     sp.teleportTo(sl, best.x, best.y, best.z, sp.getYRot(), sp.getXRot());
                  } else {
                     player.teleportTo(best.x, best.y, best.z);
                  }

                  sl.sendParticles(ParticleTypes.SMOKE, best.x, best.y + (double)player.getBbHeight() * 0.5, best.z, 20, 0.2, 0.2, 0.2, 0.02);
                  sl.playSound(null, best.x, best.y, best.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 0.8F);
                  StygianScytheItem.PendingSlash.enqueue(sl.dimension(), player.getUUID(), from, best, sl.getGameTime() + 20L);
                  player.getCooldowns().addCooldown(this, 60);
                  player.swing(hand, true);
                  return InteractionResultHolder.consume(stack);
               }
            }
         }
      }
   }

   private static boolean tryFireSoulFan(ServerLevel level, Player player, ItemStack stack) {
      long now = level.getGameTime();
      CompoundTag tag = stack.getOrCreateTag();
      long next = tag.getLong("thedulling_stygian_next_soul");
      if (now < next) {
         return false;
      } else if (!(player instanceof ServerPlayer sp)) {
         return false;
      } else {
         int manaCost = getCurrentManaCost(player);
         if (manaCost > 0 && !ManaPlayerData.spendMana(sp, manaCost)) {
            return false;
         } else {
            tag.putLong("thedulling_stygian_next_soul", now + 5L);
            float[] yawOffsets = new float[]{-10.0F, 0.0F, 10.0F};

            for (float yawOff : yawOffsets) {
               TorturedSoulEntity bolt = new TorturedSoulEntity(
                  (EntityType<? extends TorturedSoulEntity>)ThedullingModEntities.TORTURED_SOUL.get(), player, level
               );
               bolt.setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
               bolt.shootFromRotation(player, player.getXRot(), player.getYRot() + yawOff, 0.0F, 0.35F, 0.0F);
               bolt.setSilent(true);
               level.addFreshEntity(bolt);
            }

            return true;
         }
      }
   }

   private static Vec3 adjustToClearance(Level level, Player owner, Vec3 base) {
      double[] offsets = new double[]{0.0, 0.25, 0.5, 0.75, 1.0, -0.25, -0.5};

      for (double dy : offsets) {
         Vec3 p = new Vec3(base.x, base.y + dy, base.z);
         if (isTwoBlockClearBlocksOnly(level, owner, p)) {
            return p;
         }
      }

      return null;
   }

   private static boolean isTwoBlockClearBlocksOnly(Level level, Player owner, Vec3 pos) {
      double w = (double)owner.getBbWidth();
      double h = (double)owner.getBbHeight();
      AABB box = new AABB(pos.x - w / 2.0, pos.y + 0.01, pos.z - w / 2.0, pos.x + w / 2.0, pos.y + h, pos.z + w / 2.0).deflate(0.05);
      return !level.getBlockCollisions(owner, box).iterator().hasNext();
   }

   private static List<Vec3> samplePath(Vec3 from, Vec3 to, double step) {
      double dist = from.distanceTo(to);
      if (dist < 1.0E-6) {
         return Collections.emptyList();
      } else {
         int samples = Math.max(1, Mth.floor(dist / step));
         List<Vec3> path = new ArrayList<>(samples);

         for (int i = 1; i <= samples; i++) {
            double t = (double)i / (double)samples;
            path.add(from.lerp(to, t));
         }

         return path;
      }
   }

   private static void spawnSmokeTrail(ServerLevel level, Player owner, List<Vec3> path) {
      for (Vec3 p : path) {
         double y = p.y + (double)owner.getBbHeight() * 0.5;
         level.sendParticles(ParticleTypes.SMOKE, p.x, y, p.z, 4, 0.02, 0.02, 0.02, 0.01);
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(
         Component.literal(
            "RMB to cast a trio of Tortured Souls that inflict Tenebrous Curse, multiplying damage taken by 1.5x for its duration. Shift+RMB to dash forward, slashing enemies in your path. The dash does not cost mana."
         )
      );
   }

   private static final class PendingSlash {
      final ResourceKey<Level> dim;
      final UUID owner;
      final Vec3 start;
      final Vec3 end;
      final long triggerTick;
      static final List<StygianScytheItem.PendingSlash> QUEUE = new CopyOnWriteArrayList<>();

      PendingSlash(ResourceKey<Level> dim, UUID owner, Vec3 start, Vec3 end, long triggerTick) {
         this.dim = dim;
         this.owner = owner;
         this.start = start;
         this.end = end;
         this.triggerTick = triggerTick;
      }

      static void enqueue(ResourceKey<Level> dim, UUID owner, Vec3 start, Vec3 end, long triggerTick) {
         QUEUE.add(new StygianScytheItem.PendingSlash(dim, owner, start, end, triggerTick));
      }
   }

   @EventBusSubscriber(
      bus = Bus.FORGE
   )
   public static class SlashTickHandler {
      @SubscribeEvent
      public static void onServerTick(ServerTickEvent e) {
         if (e.phase == Phase.END) {
            if (!StygianScytheItem.PendingSlash.QUEUE.isEmpty()) {
               MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
               if (server != null) {
                  for (StygianScytheItem.PendingSlash job : new ArrayList<>(StygianScytheItem.PendingSlash.QUEUE)) {
                     ServerLevel level = server.getLevel(job.dim);
                     if (level == null) {
                        StygianScytheItem.PendingSlash.QUEUE.remove(job);
                     } else {
                        long now = level.getGameTime();
                        if (now >= job.triggerTick) {
                           if (level.getEntity(job.owner) instanceof Player owner) {
                              performDelayedSlash(level, owner, job.start, job.end);
                              StygianScytheItem.PendingSlash.QUEUE.remove(job);
                           } else {
                              StygianScytheItem.PendingSlash.QUEUE.remove(job);
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      private static void performDelayedSlash(ServerLevel level, Player owner, Vec3 start, Vec3 end) {
         double dist = start.distanceTo(end);
         if (!(dist < 0.75)) {
            int samples = Math.max(1, Mth.floor(dist / 0.5));
            Set<UUID> alreadyHit = new HashSet<>();
            RandomSource rng = owner.getRandom();

            for (int i = 0; i <= samples; i++) {
               double t = (double)i / (double)samples;
               Vec3 p = start.lerp(end, t);
               double y = p.y + (double)owner.getBbHeight() * 0.5;
               level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
               AABB box = new AABB(p.x - 2.0, p.y - 2.0, p.z - 2.0, p.x + 2.0, p.y + 2.0, p.z + 2.0);

               for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e != owner)) {
                  if (alreadyHit.add(target.getUUID())) {
                     DamageSource src = owner.damageSources().playerAttack(owner);
                     target.hurt(src, 7.5F);
                     target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2, false, true, true));
                     float pitch = 0.5F + rng.nextFloat() * 0.05F;
                     level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, pitch);
                     level.sendParticles(
                        ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + (double)target.getBbHeight() * 0.5, target.getZ(), 1, 0.0, 0.0, 0.0, 0.0
                     );
                  }
               }
            }
         }
      }
   }
}
