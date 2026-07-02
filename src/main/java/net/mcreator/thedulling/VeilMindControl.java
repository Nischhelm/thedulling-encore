package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.mcreator.thedulling.entity.VeilEntity;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Component.Serializer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public final class VeilMindControl {
   private static final String VEIL_GOALS_TAG = "dulling_veil_goals_added";
   private static final String VEIL_UNTIL_TAG = "dulling_veil_until";
   private static final String VEIL_REPATH_CD_TAG = "dulling_veil_repath_cd";
   private static final String HOST_VEIL_UUID_TAG = "dulling_veil_uuid";
   private static final String HOST_VEIL_LOCK_UNTIL_TAG = "dulling_veil_lock_until";
   private static final String VEIL_NAME_APPLIED_TAG = "dulling_veil_name_applied";
   private static final String VEIL_PREV_HAD_CUSTOM_TAG = "dulling_veil_prev_had_custom";
   private static final String VEIL_PREV_NAME_JSON_TAG = "dulling_veil_prev_name_json";
   private static final String VEIL_PREV_NAME_VISIBLE_TAG = "dulling_veil_prev_name_visible";
   private static final int VEIL_CONTROL_GRACE_TICKS = 20;
   private static final int REPATH_INTERVAL_TICKS = 10;
   private static final String HOST_HAD_TARGET_GOALS_TAG = "dulling_veil_had_target_goals";
   private static final double PASSIVE_RANGED_STOP_DIST = 10.0;
   private static final double PASSIVE_MOVE_SPEED = 1.2;
   private static final int PASSIVE_REPATH_INTERVAL_TICKS = 10;
   private static final String VEIL_IMMUNITY_UNTIL_TAG = "dulling_veil_immunity_until";
   private static final int VEIL_POST_CLEANSE_IMMUNITY_TICKS = 600;

   private VeilMindControl() {
   }

   public static void tickVeiledHost(Mob host) {
      if (host != null && !host.level().isClientSide) {
         long now = host.level().getGameTime();
         if (isVeiled(host)) {
            host.getPersistentData().putLong("dulling_veil_until", now + 20L);
            ensureGoals(host);
         }

         if (isUnderVeilControl(host, now)) {
            ensureVeiledName(host);
            host.setAggressive(true);
            int cd = host.getPersistentData().getInt("dulling_veil_repath_cd");
            if (cd > 0) {
               host.getPersistentData().putInt("dulling_veil_repath_cd", cd - 1);
            } else {
               LivingEntity cur = host.getTarget();
               if (!isValidTarget(host, cur)) {
                  LivingEntity pick = findNearestNonDull(host);
                  if (pick != null) {
                     host.setTarget(pick);
                     host.setLastHurtByMob(pick);
                     host.setAggressive(true);
                     host.getNavigation().moveTo(pick, 1.2);
                  } else {
                     host.setTarget(null);
                     host.getNavigation().stop();
                  }
               }

               host.getPersistentData().putInt("dulling_veil_repath_cd", 10);
            }
         } else {
            restoreVeiledName(host);
         }
      }
   }

   public static boolean isVeiled(Mob host) {
      if (host == null) {
         return false;
      } else {
         long now = host.level().getGameTime();
         CompoundTag pd = host.getPersistentData();
         return pd.hasUUID("dulling_veil_uuid") && pd.getLong("dulling_veil_lock_until") > now;
      }
   }

   private static boolean isUnderVeilControl(Mob host, long now) {
      return host.getPersistentData().getLong("dulling_veil_until") > now;
   }

   private static void ensureGoals(Mob host) {
      CompoundTag pd = host.getPersistentData();
      boolean passiveHost = !pd.getBoolean("dulling_veil_had_target_goals");
      if (passiveHost) {
         removeGoalsOfType(host.targetSelector, VeilMindControl.VeilTargetOverrideGoal.class);
         if (!hasGoalOfType(host.goalSelector, VeilMindControl.VeilRangedApproachGoal.class)) {
            host.goalSelector.addGoal(0, new VeilMindControl.VeilRangedApproachGoal(host));
         }
      } else {
         removeGoalsOfType(host.goalSelector, VeilMindControl.VeilRangedApproachGoal.class);
         if (!hasGoalOfType(host.targetSelector, VeilMindControl.VeilTargetOverrideGoal.class)) {
            host.targetSelector.addGoal(0, new VeilMindControl.VeilTargetOverrideGoal(host));
         }
      }

      pd.putBoolean("dulling_veil_goals_added", true);
   }

   private static void ensureVeiledName(Mob host) {
      CompoundTag pd = host.getPersistentData();
      if (!pd.getBoolean("dulling_veil_name_applied")) {
         boolean hadCustom = host.hasCustomName() && host.getCustomName() != null;
         pd.putBoolean("dulling_veil_prev_had_custom", hadCustom);
         pd.putBoolean("dulling_veil_prev_name_visible", host.isCustomNameVisible());
         if (hadCustom) {
            try {
               pd.putString("dulling_veil_prev_name_json", Serializer.toJson(host.getCustomName()));
            } catch (Throwable var5) {
               pd.putBoolean("dulling_veil_prev_had_custom", false);
               pd.remove("dulling_veil_prev_name_json");
               hadCustom = false;
            }
         }

         Component base = hadCustom ? host.getCustomName() : host.getType().getDescription();
         Component veiled = Component.literal("Veiled ").append(base);
         host.setCustomName(veiled);
         host.setCustomNameVisible(false);
         pd.putBoolean("dulling_veil_name_applied", true);
      }
   }

   private static void restoreVeiledName(Mob host) {
      CompoundTag pd = host.getPersistentData();
      if (pd.getBoolean("dulling_veil_name_applied")) {
         boolean hadCustom = pd.getBoolean("dulling_veil_prev_had_custom");
         boolean prevVisible = pd.getBoolean("dulling_veil_prev_name_visible");
         if (hadCustom) {
            String json = pd.getString("dulling_veil_prev_name_json");
            Component prev = null;

            try {
               prev = Serializer.fromJson(json);
            } catch (Throwable var7) {
            }

            host.setCustomName(prev);
         } else {
            host.setCustomName(null);
         }

         host.setCustomNameVisible(prevVisible);
         pd.remove("dulling_veil_name_applied");
         pd.remove("dulling_veil_prev_had_custom");
         pd.remove("dulling_veil_prev_name_json");
         pd.remove("dulling_veil_prev_name_visible");
      }
   }

   public static boolean cleanseVeil(Mob host) {
      if (host != null && !host.level().isClientSide) {
         CompoundTag pd = host.getPersistentData();
         long now = host.level().getGameTime();
         boolean hadVeilOwner = pd.hasUUID("dulling_veil_uuid");
         boolean wasControlled = pd.getLong("dulling_veil_until") > now || isVeiled(host);
         if (!hadVeilOwner && !wasControlled) {
            return false;
         } else {
            if (hadVeilOwner && host.level() instanceof ServerLevel sl) {
               UUID veilId = pd.getUUID("dulling_veil_uuid");
               if (sl.getEntity(veilId) instanceof VeilEntity veil) {
                  veil.discard();
               }
            }

            pd.putLong("dulling_veil_until", 0L);
            pd.putLong("dulling_veil_lock_until", 0L);
            host.setTarget(null);
            host.setAggressive(false);
            host.getNavigation().stop();
            restoreVeiledName(host);
            removeVeilGoals(host);
            pd.remove("dulling_veil_uuid");
            pd.remove("dulling_veil_lock_until");
            pd.remove("dulling_veil_until");
            pd.remove("dulling_veil_repath_cd");
            pd.remove("dulling_veil_had_target_goals");
            pd.putLong("dulling_veil_immunity_until", now + 600L);
            return true;
         }
      } else {
         return false;
      }
   }

   private static boolean hasGoalOfType(GoalSelector selector, Class<? extends Goal> cls) {
      for (WrappedGoal wrapped : selector.getAvailableGoals()) {
         Goal g = wrapped.getGoal();
         if (cls.isInstance(g)) {
            return true;
         }
      }

      return false;
   }

   private static void removeGoalsOfType(GoalSelector selector, Class<? extends Goal> cls) {
      List<Goal> toRemove = new ArrayList<>();

      for (WrappedGoal wrapped : selector.getAvailableGoals()) {
         Goal g = wrapped.getGoal();
         if (cls.isInstance(g)) {
            toRemove.add(g);
         }
      }

      for (Goal g : toRemove) {
         selector.removeGoal(g);
      }
   }

   private static void removeVeilGoals(Mob host) {
      CompoundTag tag = host.getPersistentData();
      if (tag.getBoolean("dulling_veil_goals_added")) {
         removeGoalsOfType(host.targetSelector, VeilMindControl.VeilTargetOverrideGoal.class);
         removeGoalsOfType(host.goalSelector, VeilMindControl.VeilRangedApproachGoal.class);
         tag.remove("dulling_veil_goals_added");
      }
   }

   private static boolean isIgnoredPlayer(LivingEntity e) {
      return !(e instanceof Player p) ? false : p.isCreative() || p.isSpectator();
   }

   private static boolean isVeiledMob(LivingEntity e) {
      if (e instanceof Mob m && isVeiled(m)) {
         return true;
      }

      return false;
   }

   public static boolean isNonDull(LivingEntity e) {
      if (e == null) {
         return false;
      } else if (ThedullingModAttributes.DULL != null && ThedullingModAttributes.DULL.get() != null) {
         return e.getAttributes() != null && e.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            ? e.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
            : true;
      } else {
         return true;
      }
   }

   private static boolean isValidTarget(Mob host, LivingEntity e) {
      if (e == null) {
         return false;
      } else if (!e.isAlive()) {
         return false;
      } else if (e == host) {
         return false;
      } else if (e instanceof VeilEntity) {
         return false;
      } else if (!isNonDull(e)) {
         return false;
      } else {
         return isIgnoredPlayer(e) ? false : !isVeiledMob(e);
      }
   }

   private static LivingEntity findNearestNonDull(Mob host) {
      double range = host.getAttributeValue(Attributes.FOLLOW_RANGE);
      AABB box = host.getBoundingBox().inflate(range);
      List<LivingEntity> list = host.level().getEntitiesOfClass(LivingEntity.class, box, e -> isValidTarget(host, e));
      return list.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(host))).orElse(null);
   }

   private static class VeilRangedApproachGoal extends Goal {
      private final Mob host;
      private int repathCd = 0;

      VeilRangedApproachGoal(Mob host) {
         this.host = host;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      private boolean isUnderControl() {
         long now = this.host.level().getGameTime();
         return this.host.getPersistentData().getLong("dulling_veil_until") > now;
      }

      public boolean canUse() {
         return this.isUnderControl();
      }

      public boolean canContinueToUse() {
         return this.isUnderControl();
      }

      public void start() {
         this.repathCd = 0;
      }

      public void stop() {
         this.host.getNavigation().stop();
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void tick() {
         LivingEntity t = this.host.getTarget();
         if (!VeilMindControl.isValidTarget(this.host, t)) {
            LivingEntity pick = VeilMindControl.findNearestNonDull(this.host);
            if (pick == null) {
               this.host.setTarget(null);
               this.host.getNavigation().stop();
               return;
            }

            this.host.setTarget(pick);
            this.host.setLastHurtByMob(pick);
            this.host.setAggressive(true);
            t = pick;
            this.repathCd = 0;
         }

         double stop2 = 100.0;
         double dist2 = this.host.distanceToSqr(t);
         if (dist2 > stop2) {
            if (this.repathCd-- <= 0) {
               this.host.getNavigation().moveTo(t, 1.2);
               this.repathCd = 10;
            }
         } else {
            this.host.getNavigation().stop();
         }

         this.host.getLookControl().setLookAt(t, 30.0F, 30.0F);
      }
   }

   private static class VeilTargetOverrideGoal extends NearestAttackableTargetGoal<LivingEntity> {
      private final Mob host;

      VeilTargetOverrideGoal(final Mob host) {
         super(host, LivingEntity.class, 0, true, false, new Predicate<LivingEntity>() {
            public boolean test(LivingEntity e) {
               return VeilMindControl.isValidTarget(host, e);
            }
         });
         this.host = host;
      }

      private boolean isUnderControl() {
         long now = this.host.level().getGameTime();
         return this.host.getPersistentData().getLong("dulling_veil_until") > now;
      }

      public boolean canUse() {
         return this.isUnderControl() && super.canUse();
      }

      public boolean canContinueToUse() {
         return this.isUnderControl() && super.canContinueToUse();
      }
   }
}
