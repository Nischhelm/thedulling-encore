package net.mcreator.thedulling.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.mcreator.thedullingmixin.LevelRendererWeatherAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public class BloodRainRenderer {
   public static final ResourceLocation VANILLA_RAIN_TEXTURE = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/environment/rain.png");
   public static final ResourceLocation CUSTOM_BLOOD_RAIN_TEXTURE = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/environment/blood_rain.png");
   public static boolean USE_CUSTOM_TEXTURE = false;
   public static int RADIUS = 10;
   public static int VERTICAL_RADIUS = 10;
   public static int RED = 145;
   public static int GREEN = 0;
   public static int BLUE = 8;
   public static int BASE_ALPHA = 155;
   public static float TEXTURE_V_SCALE = 0.25F;
   public static float FALL_DIRECTION_SIGN = 1.0F;

   private BloodRainRenderer() {
   }

   public static void renderBloodRainInVanillaWeatherPass(
      LevelRenderer levelRenderer, LightTexture lightTexture, float partialTick, double cameraX, double cameraY, double cameraZ
   ) {
      Minecraft minecraft = Minecraft.getInstance();
      ClientLevel level = minecraft.level;
      if (level != null && minecraft.player != null) {
         if (level.dimension() == Level.OVERWORLD) {
            if (BloodRainClientState.shouldRenderIn(level)) {
               float strength = BloodRainClientState.getVisualStrength();
               if (!(strength <= 0.01F)) {
                  float[] rainSizeX = ((LevelRendererWeatherAccessor)levelRenderer).thedulling$rainSizeX();
                  float[] rainSizeZ = ((LevelRendererWeatherAccessor)levelRenderer).thedulling$rainSizeZ();
                  if (rainSizeX != null && rainSizeZ != null && rainSizeX.length >= 1024 && rainSizeZ.length >= 1024) {
                     ResourceLocation texture = USE_CUSTOM_TEXTURE ? CUSTOM_BLOOD_RAIN_TEXTURE : VANILLA_RAIN_TEXTURE;
                     int cameraBlockX = Mth.floor(cameraX);
                     int cameraBlockY = Mth.floor(cameraY);
                     int cameraBlockZ = Mth.floor(cameraZ);
                     int radius = Mth.clamp(RADIUS, 1, 15);
                     lightTexture.turnOnLightLayer();
                     RenderSystem.disableCull();
                     RenderSystem.enableBlend();
                     RenderSystem.defaultBlendFunc();
                     RenderSystem.enableDepthTest();
                     RenderSystem.depthMask(false);
                     RenderSystem.setShader(GameRenderer::getParticleShader);
                     RenderSystem.setShaderTexture(0, texture);
                     Tesselator tesselator = Tesselator.getInstance();
                     BufferBuilder buffer = tesselator.getBuilder();
                     buffer.begin(Mode.QUADS, DefaultVertexFormat.PARTICLE);
                     MutableBlockPos mutable = new MutableBlockPos();
                     RandomSource random = RandomSource.create();
                     boolean drewAny = false;
                     long boundedGameTime = level.getGameTime() & 131071L;

                     for (int z = cameraBlockZ - radius; z <= cameraBlockZ + radius; z++) {
                        for (int x = cameraBlockX - radius; x <= cameraBlockX + radius; x++) {
                           int dxFromCamera = x - cameraBlockX;
                           int dzFromCamera = z - cameraBlockZ;
                           float distance = Mth.sqrt((float)(dxFromCamera * dxFromCamera + dzFromCamera * dzFromCamera));
                           if (!(distance > (float)radius)) {
                              int normalX = dxFromCamera + 16;
                              int normalZ = dzFromCamera + 16;
                              if (normalX >= 0 && normalX < 32 && normalZ >= 0 && normalZ < 32) {
                                 int normalIndex = normalZ * 32 + normalX;
                                 if (level.hasChunkAt(new BlockPos(x, level.getMinBuildHeight(), z))) {
                                    int surfaceY = level.getHeight(Types.MOTION_BLOCKING, x, z);
                                    int yMin = cameraBlockY - VERTICAL_RADIUS;
                                    int yMax = cameraBlockY + VERTICAL_RADIUS;
                                    if (yMin < surfaceY) {
                                       yMin = surfaceY;
                                    }

                                    if (yMax < surfaceY) {
                                       yMax = surfaceY;
                                    }

                                    if (yMin < yMax) {
                                       int lightY = surfaceY < cameraBlockY ? cameraBlockY : surfaceY;
                                       mutable.set(x, lightY, z);
                                       int packedLight = LevelRenderer.getLightColor(level, mutable);
                                       float distanceFade = 1.0F - distance / (float)radius;
                                       distanceFade = Mth.clamp(distanceFade, 0.0F, 1.0F);
                                       int alpha = (int)((float)BASE_ALPHA * strength * (0.5F + distanceFade * 0.5F));
                                       if (alpha > 2) {
                                          long randomSeed = (long)(x * x * 3121 + x * 45238971) ^ (long)(z * z * 418711 + z * 13761);
                                          random.setSeed(randomSeed);
                                          int columnAnimationSeed = (int)(randomSeed & 31L);
                                          float fallSpeed = 3.0F + random.nextFloat();
                                          float vShift = FALL_DIRECTION_SIGN
                                             * (((float)(boundedGameTime + (long)columnAnimationSeed) + partialTick) / 32.0F)
                                             * fallSpeed;
                                          float vMin = (float)yMin * TEXTURE_V_SCALE + vShift;
                                          float vMax = (float)yMax * TEXTURE_V_SCALE + vShift;
                                          double offsetX = (double)rainSizeX[normalIndex] * 0.5;
                                          double offsetZ = (double)rainSizeZ[normalIndex] * 0.5;
                                          double localX = (double)x - cameraX + 0.5;
                                          double localZ = (double)z - cameraZ + 0.5;
                                          double localYMin = (double)yMin - cameraY;
                                          double localYMax = (double)yMax - cameraY;
                                          buffer.vertex(localX - offsetX, localYMin, localZ - offsetZ)
                                             .uv(0.0F, vMin)
                                             .color(RED, GREEN, BLUE, alpha)
                                             .uv2(packedLight)
                                             .endVertex();
                                          buffer.vertex(localX + offsetX, localYMin, localZ + offsetZ)
                                             .uv(1.0F, vMin)
                                             .color(RED, GREEN, BLUE, alpha)
                                             .uv2(packedLight)
                                             .endVertex();
                                          buffer.vertex(localX + offsetX, localYMax, localZ + offsetZ)
                                             .uv(1.0F, vMax)
                                             .color(RED, GREEN, BLUE, alpha)
                                             .uv2(packedLight)
                                             .endVertex();
                                          buffer.vertex(localX - offsetX, localYMax, localZ - offsetZ)
                                             .uv(0.0F, vMax)
                                             .color(RED, GREEN, BLUE, alpha)
                                             .uv2(packedLight)
                                             .endVertex();
                                          drewAny = true;
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }

                     if (drewAny) {
                        BufferUploader.drawWithShader(buffer.end());
                     } else {
                        buffer.end();
                     }

                     RenderSystem.depthMask(true);
                     RenderSystem.disableBlend();
                     RenderSystem.enableCull();
                     lightTexture.turnOffLightLayer();
                  }
               }
            }
         }
      }
   }
}
