package net.mcreator.thedulling.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class DrifterwarpParticle extends TextureSheetParticle {
   private static final int FADE_TICKS = 20;
   private static final float MAX_ALPHA = 0.85F;
   private final SpriteSet spriteSet;
   private float angularVelocity;
   private float angularAcceleration;

   public static DrifterwarpParticle.DrifterwarpParticleProvider provider(SpriteSet spriteSet) {
      return new DrifterwarpParticle.DrifterwarpParticleProvider(spriteSet);
   }

   protected DrifterwarpParticle(ClientLevel world, double x, double y, double z, double vx, double vy, double vz, SpriteSet spriteSet) {
      super(world, x, y, z);
      this.spriteSet = spriteSet;
      this.setSize(0.2F, 0.2F);
      this.lifetime = Math.max(45, 60 + (this.random.nextInt(41) - 20));
      this.gravity = -0.5F;
      this.hasPhysics = false;
      this.xd = vx;
      this.yd = vy;
      this.zd = vz;
      this.angularVelocity = 0.03F + this.random.nextFloat() * 0.035F;
      this.angularAcceleration = 0.0025F + this.random.nextFloat() * 0.004F;
      this.setAlpha(0.0F);
      this.pickSprite(spriteSet);
   }

   public int getLightColor(float partialTick) {
      return 15728880;
   }

   public ParticleRenderType getRenderType() {
      return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
   }

   public void tick() {
      super.tick();
      this.oRoll = this.roll;
      this.roll = this.roll + this.angularVelocity;
      this.angularVelocity = this.angularVelocity + this.angularAcceleration;
      this.updateFadeAlpha();
   }

   private void updateFadeAlpha() {
      float fadeIn = Mth.clamp((float)this.age / 20.0F, 0.0F, 1.0F);
      float fadeOut = Mth.clamp((float)(this.lifetime - this.age) / 20.0F, 0.0F, 1.0F);
      float fade = Math.min(fadeIn, fadeOut);
      fade = fade * fade * (3.0F - 2.0F * fade);
      this.setAlpha(0.85F * fade);
   }

   public static class DrifterwarpParticleProvider implements ParticleProvider<SimpleParticleType> {
      private final SpriteSet spriteSet;

      public DrifterwarpParticleProvider(SpriteSet spriteSet) {
         this.spriteSet = spriteSet;
      }

      public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
         return new DrifterwarpParticle(worldIn, x, y, z, xSpeed, ySpeed, zSpeed, this.spriteSet);
      }
   }
}
