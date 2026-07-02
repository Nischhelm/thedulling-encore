package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.mcreator.thedulling.GorelickTrust;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PlayMessages.SpawnEntity;

public class GorelickHealerEntity extends GorelickEntity {
   private static final TagKey<EntityType<?>> GORELICK_KIND_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "gorelick"));
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final int PLAYER_TRUST_HEAL = 300;
   private static final int PLAYER_TRUST_PRIORITY = 900;
   private static final double SEARCH_R = 16.0;
   private static final double HEAL_R = 8.0;

   public GorelickHealerEntity(SpawnEntity packet, Level world) {
      this((EntityType<? extends GorelickHealerEntity>)ThedullingModEntities.GORELICK_HEALER.get(), world);
   }

   public GorelickHealerEntity(EntityType<? extends GorelickHealerEntity> type, Level world) {
      super(type, world);
      this.setCustomName(Component.literal("Gorelick Healer"));
      this.setCustomNameVisible(true);
   }

   @Override
   protected void addProfessionGoals() {
      this.goalSelector.addGoal(0, new GorelickHealerEntity.HealAlliesWithPotionsGoal(this));
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      return GorelickEntity.createAttributes();
   }

   private static class HealAlliesWithPotionsGoal extends Goal {
      private final GorelickHealerEntity mob;
      @Nullable
      private LivingEntity healTarget;
      private boolean regenThrown;
      private int throwCooldown;

      HealAlliesWithPotionsGoal(GorelickHealerEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         if (this.mob.hurtTime > 0) {
            return false;
         } else {
            this.healTarget = this.findBestHealTarget();
            return this.healTarget != null;
         }
      }

      public boolean canContinueToUse() {
         if (this.healTarget == null) {
            return false;
         } else if (!this.healTarget.isAlive()) {
            return false;
         } else if (!this.needsHealing(this.healTarget)) {
            return false;
         } else {
            return this.mob.hurtTime > 0 ? false : !(this.mob.distanceToSqr(this.healTarget) > 400.0);
         }
      }

      public void start() {
         this.regenThrown = false;
         this.throwCooldown = 0;
         this.mob.setTarget(null);
         this.mob.setAggressive(false);
      }

      public void stop() {
         this.healTarget = null;
         this.regenThrown = false;
         this.throwCooldown = 0;
         this.mob.getNavigation().stop();
      }

      public void tick() {
         if (this.healTarget != null) {
            if (this.mob.hurtTime > 0) {
               LivingEntity attacker = this.mob.getLastHurtByMob();
               if (attacker != null && attacker.isAlive()) {
                  this.mob.setTarget(attacker);
                  this.mob.setAggressive(true);
               }

               this.healTarget = null;
            } else {
               this.mob.setTarget(null);
               this.mob.setAggressive(false);
               this.mob.getLookControl().setLookAt(this.healTarget, 30.0F, 30.0F);
               double d2 = this.mob.distanceToSqr(this.healTarget);
               double healR2 = 64.0;
               if (d2 > healR2) {
                  this.mob.getNavigation().moveTo(this.healTarget, 1.15);
               } else {
                  this.mob.getNavigation().stop();
                  if (this.throwCooldown > 0) {
                     this.throwCooldown--;
                  } else if (this.mob.hasLineOfSight(this.healTarget)) {
                     Potion potion;
                     if (!this.regenThrown) {
                        potion = Potions.REGENERATION;
                     } else {
                        potion = Potions.HEALING;
                     }

                     Vec3 aim = this.findSafeAimPoint(this.healTarget);
                     if (aim == null) {
                        LivingEntity threat = this.findAssistEnemyNear(this.healTarget);
                        if (threat != null) {
                           this.mob.setTarget(threat);
                           this.mob.setAggressive(true);
                           this.mob.getNavigation().moveTo(threat, 1.2);
                           this.healTarget = null;
                        } else {
                           this.throwCooldown = 10;
                        }
                     } else {
                        this.throwSplashPotion(potion, aim);
                        if (!this.regenThrown) {
                           this.regenThrown = true;
                           this.throwCooldown = 12;
                        } else {
                           this.throwCooldown = 20 + this.mob.getRandom().nextInt(11);
                        }
                     }
                  }
               }
            }
         }
      }

      private LivingEntity findBestHealTarget() {
         Level level = this.mob.level();
         if (level.isClientSide) {
            return null;
         } else {
            AABB box = this.mob.getBoundingBox().inflate(16.0, 6.0, 16.0);
            LivingEntity bestGorelick = null;
            double bestGorelickHpPct = 2.0;
            double bestGorelickDist = Double.MAX_VALUE;

            for (LivingEntity e : level.getEntitiesOfClass(
               LivingEntity.class,
               box,
               ex -> ex != null && ex.isAlive() && ex != this.mob && ex.getType().is(GorelickHealerEntity.GORELICK_KIND_TAG) && this.needsHealing(ex)
            )) {
               double pct = this.healthPct(e);
               double dist = this.mob.distanceToSqr(e);
               if (pct < bestGorelickHpPct || pct == bestGorelickHpPct && dist < bestGorelickDist) {
                  bestGorelickHpPct = pct;
                  bestGorelickDist = dist;
                  bestGorelick = e;
               }
            }

            Player bestPlayer = null;
            int bestTrust = -1;
            double bestPlayerHpPct = 2.0;
            double bestPlayerDist = Double.MAX_VALUE;

            for (Player p : level.getEntitiesOfClass(Player.class, box, px -> px != null && px.isAlive() && this.needsHealing(px))) {
               int trust = GorelickTrust.getTrust(p);
               if (trust >= 300) {
                  double pct = this.healthPct(p);
                  double dist = this.mob.distanceToSqr(p);
                  if (trust > bestTrust || trust == bestTrust && pct < bestPlayerHpPct || trust == bestTrust && pct == bestPlayerHpPct && dist < bestPlayerDist
                     )
                   {
                     bestTrust = trust;
                     bestPlayerHpPct = pct;
                     bestPlayerDist = dist;
                     bestPlayer = p;
                  }
               }
            }

            if (bestPlayer != null && bestTrust >= 900) {
               return bestPlayer;
            } else {
               return (LivingEntity)(bestGorelick != null ? bestGorelick : bestPlayer);
            }
         }
      }

      private boolean needsHealing(LivingEntity e) {
         return e.getHealth() < e.getMaxHealth() - 0.01F;
      }

      private double healthPct(LivingEntity e) {
         return (double)e.getHealth() / (double)e.getMaxHealth();
      }

      @Nullable
      private LivingEntity findAssistEnemyNear(LivingEntity protectedTarget) {
         double r = 10.0;
         AABB box = protectedTarget.getBoundingBox().inflate(r, 4.0, r);
         List<LivingEntity> enemies = this.mob
            .level()
            .getEntitiesOfClass(
               LivingEntity.class, box, ex -> ex != null && ex.isAlive() && ex != this.mob && ex != protectedTarget && this.isEnemyForSplashAvoid(ex)
            );
         LivingEntity best = null;
         double bestScore = Double.MAX_VALUE;

         for (LivingEntity e : enemies) {
            double score = protectedTarget.distanceToSqr(e);
            if (e instanceof Mob m && m.getTarget() == protectedTarget) {
               score -= 10000.0;
            }

            score += this.mob.distanceToSqr(e) * 0.05;
            if (score < bestScore) {
               bestScore = score;
               best = e;
            }
         }

         return best;
      }

      @Nullable
      private Vec3 findSafeAimPoint(LivingEntity target) {
         Vec3 t = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
         Vec3[] candidates = new Vec3[]{
            t,
            t.add(1.2, 0.0, 0.0),
            t.add(-1.2, 0.0, 0.0),
            t.add(0.0, 0.0, 1.2),
            t.add(0.0, 0.0, -1.2),
            t.add(0.9, 0.0, 0.9),
            t.add(0.9, 0.0, -0.9),
            t.add(-0.9, 0.0, 0.9),
            t.add(-0.9, 0.0, -0.9)
         };
         Vec3 best = null;
         double bestDist = Double.MAX_VALUE;

         for (Vec3 c : candidates) {
            if (!(c.distanceToSqr(t) > 2.5600000000000005) && this.isSplashSafe(c, target)) {
               double d = c.distanceToSqr(t);
               if (d < bestDist) {
                  bestDist = d;
                  best = c;
               }
            }
         }

         return best;
      }

      private boolean isSplashSafe(Vec3 impact, LivingEntity intended) {
         double r = 3.75;
         AABB area = new AABB(impact.x - r, impact.y - 2.0, impact.z - r, impact.x + r, impact.y + 2.0, impact.z + r);

         for (LivingEntity e : this.mob.level().getEntitiesOfClass(LivingEntity.class, area, ex -> ex != null && ex.isAlive() && ex != intended)) {
            if (this.isEnemyForSplashAvoid(e)) {
               return false;
            }
         }

         return true;
      }

      private boolean isEnemyForSplashAvoid(LivingEntity e) {
         if (e.getType().is(GorelickHealerEntity.GORELICK_KIND_TAG)) {
            return false;
         } else if (e instanceof Player p) {
            return GorelickTrust.getTrust(p) < 300;
         } else if (e.getType().is(GorelickHealerEntity.DULL_TAG)) {
            return true;
         } else {
            if (e instanceof Mob m && VeilMindControl.isVeiled(m)) {
               return true;
            }

            return e instanceof Monster;
         }
      }

      private void throwSplashPotion(Potion potion, Vec3 aim) {
         if (this.mob.level() instanceof ServerLevel sl) {
            ItemStack var19 = PotionUtils.setPotion(new ItemStack(Items.SPLASH_POTION), potion);
            ThrownPotion proj = new ThrownPotion(sl, this.mob);
            proj.setItem(var19);
            double sx = this.mob.getX();
            double sy = this.mob.getEyeY() - 0.1;
            double sz = this.mob.getZ();
            proj.setPos(sx, sy, sz);
            double dx = aim.x - sx;
            double dz = aim.z - sz;
            double dy = aim.y - sy;
            float horiz = Mth.sqrt((float)(dx * dx + dz * dz));
            proj.shoot(dx, dy + (double)(horiz * 0.2F), dz, 0.75F, 0.25F);
            sl.addFreshEntity(proj);
            this.mob.swing(InteractionHand.MAIN_HAND);
         }
      }
   }
}
