package net.mcreator.thedulling.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class RubbleParticle extends TextureSheetParticle {
   private final SpriteSet spriteSet;
   private float angularVelocity;
   private float angularDrag;

   public static RubbleParticle.RubbleParticleProvider provider(SpriteSet spriteSet) {
      return new RubbleParticle.RubbleParticleProvider(spriteSet);
   }

   protected RubbleParticle(ClientLevel world, double x, double y, double z, double vx, double vy, double vz, SpriteSet spriteSet) {
      super(world, x, y, z);
      this.spriteSet = spriteSet;
      this.setSize(0.5F, 0.5F);
      this.lifetime = 35 + this.random.nextInt(21);
      this.gravity = 0.65F;
      this.hasPhysics = true;
      this.xd = vx;
      this.yd = vy;
      this.zd = vz;
      this.friction = 0.97F;
      this.roll = this.random.nextFloat() * (float) (Math.PI * 2);
      this.oRoll = this.roll;
      this.angularVelocity = (this.random.nextFloat() - 0.5F) * 0.65F;
      if (Math.abs(this.angularVelocity) < 0.12F) {
         this.angularVelocity = this.angularVelocity < 0.0F ? -0.12F : 0.12F;
      }

      this.angularDrag = 0.96F + this.random.nextFloat() * 0.025F;
      this.quadSize = this.quadSize * (0.85F + this.random.nextFloat() * 0.35F);
      this.pickSprite(spriteSet);
   }

   public ParticleRenderType getRenderType() {
      return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
   }

   public void tick() {
      super.tick();
      this.oRoll = this.roll;
      this.roll = this.roll + this.angularVelocity;
      this.angularVelocity = this.angularVelocity * this.angularDrag;
      if (this.onGround && this.age > 8 && this.xd * this.xd + this.zd * this.zd < 0.0025) {
         this.remove();
      }
   }

   public static class RubbleParticleProvider implements ParticleProvider<SimpleParticleType> {
      private final SpriteSet spriteSet;

      public RubbleParticleProvider(SpriteSet spriteSet) {
         this.spriteSet = spriteSet;
      }

      public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
         return new RubbleParticle(worldIn, x, y, z, xSpeed, ySpeed, zSpeed, this.spriteSet);
      }
   }
}
