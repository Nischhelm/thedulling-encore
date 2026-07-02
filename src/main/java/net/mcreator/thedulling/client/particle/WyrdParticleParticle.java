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
public class WyrdParticleParticle extends TextureSheetParticle {
   private final SpriteSet spriteSet;
   private static final float BASE_ALPHA = 0.95F;
   private static final int FADE_TICKS = 20;

   public static WyrdParticleParticle.WyrdParticleParticleProvider provider(SpriteSet spriteSet) {
      return new WyrdParticleParticle.WyrdParticleParticleProvider(spriteSet);
   }

   protected WyrdParticleParticle(ClientLevel world, double x, double y, double z, double vx, double vy, double vz, SpriteSet spriteSet) {
      super(world, x, y, z);
      this.spriteSet = spriteSet;
      this.setSize(0.05F, 0.05F);
      this.lifetime = Math.max(24, 28 + this.random.nextInt(6));
      this.gravity = 0.0F;
      this.hasPhysics = false;
      this.xd = 0.0;
      this.yd = 0.0;
      this.zd = 0.0;
      this.pickSprite(spriteSet);
      this.setAlpha(0.0F);
      this.setColor(1.0F, 1.0F, 1.0F);
   }

   public int getLightColor(float partialTick) {
      return 15728880;
   }

   public ParticleRenderType getRenderType() {
      return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
   }

   public void tick() {
      this.updateAlpha();
      super.tick();
   }

   private void updateAlpha() {
      int age = this.age;
      int life = this.lifetime;
      int fadeIn = Math.min(20, Math.max(1, life / 2));
      int fadeOut = Math.min(20, Math.max(1, life / 2));
      float a;
      if (age <= fadeIn) {
         a = (float)age / (float)fadeIn;
      } else if (age >= life - fadeOut) {
         a = (float)(life - age) / (float)fadeOut;
      } else {
         a = 1.0F;
      }

      a = Mth.clamp(a, 0.0F, 1.0F);
      a = a * a * (3.0F - 2.0F * a);
      this.setAlpha(a * 0.95F);
   }

   public static class WyrdParticleParticleProvider implements ParticleProvider<SimpleParticleType> {
      private final SpriteSet spriteSet;

      public WyrdParticleParticleProvider(SpriteSet spriteSet) {
         this.spriteSet = spriteSet;
      }

      public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
         return new WyrdParticleParticle(worldIn, x, y, z, xSpeed, ySpeed, zSpeed, this.spriteSet);
      }
   }
}
