package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.entity.ColossusEntity;
import net.minecraft.world.entity.LivingEntity;

public class ColossusSpecialController {
   public static final int SA_NONE = 0;
   public static final int SA_BEAM = 1;
   public static final int SA_ROAR = 2;
   public static final int SA_FIRE_GRID = 3;
   public static final int SA_LEAP = 4;
   private final ColossusEntity col;
   private final List<IColossusSpecial> pool = new ArrayList<>();
   private IColossusSpecial active = null;
   private int cooldown = 0;
   private int lastSpecial = 0;

   public ColossusSpecialController(ColossusEntity col) {
      this.col = col;
      this.pool.add(new SpecialBeam());
      this.pool.add(new SpecialRoar());
      this.pool.add(new SpecialFireGrid());
      this.pool.add(new SpecialLeap());
   }

   private int rollCooldown() {
      return 140 + this.col.getRandom().nextInt(61);
   }

   private IColossusSpecial pickNext() {
      if (this.pool.isEmpty()) {
         return null;
      } else {
         IColossusSpecial pick;
         do {
            pick = this.pool.get(this.col.getRandom().nextInt(this.pool.size()));
         } while (this.pool.size() > 1 && pick.id() == this.lastSpecial);

         return pick;
      }
   }

   public void tickServer() {
      if (this.active != null && this.col.isSpecialActive()) {
         this.col.setSpecialRemain(this.col.getSpecialRemain() - 1);
         boolean endEarly = this.active.tick(this.col);
         if (endEarly || this.col.getSpecialRemain() <= 0) {
            this.endActive();
         }
      } else {
         if (this.cooldown > 0) {
            this.cooldown--;
         }

         LivingEntity target = this.col.getTarget();
         if (target != null && target.isAlive()) {
            if (this.cooldown <= 0) {
               IColossusSpecial next = this.pickNext();
               if (next != null) {
                  this.start(next, target);
               }
            }
         }
      }
   }

   private void start(IColossusSpecial special, LivingEntity target) {
      this.cooldown = this.rollCooldown();
      this.lastSpecial = special.id();
      this.active = special;
      this.col.beginSpecial(special.id(), special.durationTicks(this.col));
      special.start(this.col, target);
   }

   private void endActive() {
      int type = this.col.getSpecialType();

      try {
         if (this.active != null) {
            this.active.finish(this.col);
         }
      } finally {
         this.active = null;
         this.col.endSpecial(type);
      }
   }
}
