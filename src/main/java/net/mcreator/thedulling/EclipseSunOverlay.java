package net.mcreator.thedulling;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.math.Axis;
import java.util.List;
import java.util.function.Supplier;
import net.mcreator.thedulling.entity.UmbralBlackHoleEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.ViewportEvent.ComputeFogColor;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.MOD
)
public class EclipseSunOverlay {
   @SubscribeEvent
   public static void commonSetup(FMLCommonSetupEvent event) {
      event.enqueueWork(
         () -> {
            ThedullingMod.addNetworkMessage(
               EclipseSunOverlay.EclipseSyncMessage.class,
               EclipseSunOverlay.EclipseSyncMessage::encode,
               EclipseSunOverlay.EclipseSyncMessage::decode,
               EclipseSunOverlay.EclipseSyncMessage::handle
            );
            ThedullingMod.addNetworkMessage(
               EclipseSunOverlay.DarkSkySyncMessage.class,
               EclipseSunOverlay.DarkSkySyncMessage::encode,
               EclipseSunOverlay.DarkSkySyncMessage::decode,
               EclipseSunOverlay.DarkSkySyncMessage::handle
            );
         }
      );
      MinecraftForge.EVENT_BUS.register(EclipseSunOverlay.ForgeEvents.class);
   }

   @EventBusSubscriber(
      modid = "thedulling",
      bus = Bus.FORGE,
      value = {Dist.CLIENT}
   )
   public static class ClientEvents {
      private static final ResourceLocation UMBRAL_BLACK_HOLE_TEXTURE = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/umbral_black_hole.png");

      @SubscribeEvent
      public static void onRenderLevelStage(RenderLevelStageEvent event) {
         if (event.getStage() == Stage.AFTER_SKY) {
            if (EclipseSunOverlay.EclipseState.isEclipseActive()) {
               Minecraft mc = Minecraft.getInstance();
               ClientLevel level = mc.level;
               if (level != null) {
                  if (level.dimension().equals(Level.OVERWORLD)) {
                     PoseStack poseStack = event.getPoseStack();
                     float partialTick = event.getPartialTick();
                     float timeOfDay = level.getTimeOfDay(partialTick);
                     poseStack.pushPose();
                     poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
                     poseStack.mulPose(Axis.XP.rotationDegrees(timeOfDay * 360.0F));
                     Tesselator tesselator = Tesselator.getInstance();
                     BufferBuilder buffer = tesselator.getBuilder();
                     RenderSystem.enableBlend();
                     RenderSystem.defaultBlendFunc();
                     RenderSystem.setShader(GameRenderer::getPositionColorShader);
                     Matrix4f matrix4f = poseStack.last().pose();
                     float size = 6.0F;
                     float y = 100.0F;
                     int alpha = 255;
                     buffer.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
                     buffer.vertex(matrix4f, -size, y, -size).color(0, 0, 0, alpha).endVertex();
                     buffer.vertex(matrix4f, size, y, -size).color(0, 0, 0, alpha).endVertex();
                     buffer.vertex(matrix4f, size, y, size).color(0, 0, 0, alpha).endVertex();
                     buffer.vertex(matrix4f, -size, y, size).color(0, 0, 0, alpha).endVertex();
                     tesselator.end();
                     RenderSystem.disableBlend();
                     poseStack.popPose();
                  }
               }
            }
         }
      }

      @SubscribeEvent
      public static void onRenderBlackHoles(RenderLevelStageEvent event) {
         if (event.getStage() == Stage.AFTER_PARTICLES) {
            Minecraft mc = Minecraft.getInstance();
            ClientLevel level = mc.level;
            if (level != null && mc.player != null) {
               PoseStack poseStack = event.getPoseStack();
               Camera camera = event.getCamera();
               float partialTick = event.getPartialTick();
               AABB searchBox = mc.player.getBoundingBox().inflate(128.0);
               List<UmbralBlackHoleEntity> blackHoles = level.getEntitiesOfClass(UmbralBlackHoleEntity.class, searchBox);
               if (!blackHoles.isEmpty()) {
                  Vec3 camPos = camera.getPosition();
                  Tesselator tesselator = Tesselator.getInstance();
                  BufferBuilder buffer = tesselator.getBuilder();

                  for (UmbralBlackHoleEntity hole : blackHoles) {
                     double x = hole.getX();
                     double y = hole.getY();
                     double z = hole.getZ();
                     poseStack.pushPose();
                     poseStack.translate((float)(x - camPos.x), (float)(y - camPos.y), (float)(z - camPos.z));
                     Vec3 toCam = camPos.subtract(x, y, z);
                     double yawRad = Math.atan2(toCam.x, toCam.z);
                     poseStack.mulPose(Axis.YP.rotation((float)yawRad));
                     Matrix4f matrix4f = poseStack.last().pose();
                     RenderSystem.enableDepthTest();
                     RenderSystem.depthMask(true);
                     RenderSystem.enableBlend();
                     RenderSystem.defaultBlendFunc();
                     RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
                     RenderSystem.setShaderTexture(0, UMBRAL_BLACK_HOLE_TEXTURE);
                     float baseRadius = 3.0F;
                     float radius = baseRadius * hole.getVisualScale(partialTick);
                     int alpha = 255;
                     buffer.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                     buffer.vertex(matrix4f, -radius, -radius, 0.0F).uv(0.0F, 0.0F).color(0, 0, 0, alpha).endVertex();
                     buffer.vertex(matrix4f, radius, -radius, 0.0F).uv(1.0F, 0.0F).color(0, 0, 0, alpha).endVertex();
                     buffer.vertex(matrix4f, radius, radius, 0.0F).uv(1.0F, 1.0F).color(0, 0, 0, alpha).endVertex();
                     buffer.vertex(matrix4f, -radius, radius, 0.0F).uv(0.0F, 1.0F).color(0, 0, 0, alpha).endVertex();
                     tesselator.end();
                     RenderSystem.disableBlend();
                     poseStack.popPose();
                  }
               }
            }
         }
      }

      @SubscribeEvent
      public static void onFogColor(ComputeFogColor event) {
         if (EclipseSunOverlay.DarkSkyState.isDarkSkyActive()) {
            Minecraft mc = Minecraft.getInstance();
            ClientLevel level = mc.level;
            if (level != null) {
               if (level.dimension().equals(Level.OVERWORLD)) {
                  if (level.isDay()) {
                     float r = event.getRed();
                     float g = event.getGreen();
                     float b = event.getBlue();
                     float brightnessFactor = 0.35F;
                     float grey = (r + g + b) / 3.0F;
                     float newR = grey * 0.7F * brightnessFactor;
                     float newG = grey * 0.9F * brightnessFactor;
                     float newB = (b * 0.9F + grey * 0.1F) * brightnessFactor;
                     event.setRed(newR);
                     event.setGreen(newG);
                     event.setBlue(newB);
                  }
               }
            }
         }
      }
   }

   public static class DarkSkyState {
      private static boolean darkSkyActive = false;

      public static boolean isDarkSkyActive() {
         return darkSkyActive;
      }

      public static void setDarkSkyActive(boolean active) {
         darkSkyActive = active;
      }

      public static boolean toggle() {
         darkSkyActive = !darkSkyActive;
         return darkSkyActive;
      }
   }

   public static class DarkSkySyncMessage {
      public final boolean active;

      public DarkSkySyncMessage(boolean active) {
         this.active = active;
      }

      public static void encode(EclipseSunOverlay.DarkSkySyncMessage msg, FriendlyByteBuf buf) {
         buf.writeBoolean(msg.active);
      }

      public static EclipseSunOverlay.DarkSkySyncMessage decode(FriendlyByteBuf buf) {
         return new EclipseSunOverlay.DarkSkySyncMessage(buf.readBoolean());
      }

      public static void handle(EclipseSunOverlay.DarkSkySyncMessage msg, Supplier<Context> ctx) {
         Context context = ctx.get();
         context.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
               EclipseSunOverlay.DarkSkyState.setDarkSkyActive(msg.active);
            }
         });
         context.setPacketHandled(true);
      }
   }

   public static class EclipseState {
      private static boolean eclipseActive = false;

      public static boolean isEclipseActive() {
         return eclipseActive;
      }

      public static void setEclipseActive(boolean active) {
         eclipseActive = active;
      }

      public static boolean toggle() {
         eclipseActive = !eclipseActive;
         return eclipseActive;
      }
   }

   public static class EclipseSyncMessage {
      public final boolean active;

      public EclipseSyncMessage(boolean active) {
         this.active = active;
      }

      public static void encode(EclipseSunOverlay.EclipseSyncMessage msg, FriendlyByteBuf buf) {
         buf.writeBoolean(msg.active);
      }

      public static EclipseSunOverlay.EclipseSyncMessage decode(FriendlyByteBuf buf) {
         return new EclipseSunOverlay.EclipseSyncMessage(buf.readBoolean());
      }

      public static void handle(EclipseSunOverlay.EclipseSyncMessage msg, Supplier<Context> ctx) {
         Context context = ctx.get();
         context.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
               EclipseSunOverlay.EclipseState.setEclipseActive(msg.active);
            }
         });
         context.setPacketHandled(true);
      }
   }

   @EventBusSubscriber(
      modid = "thedulling",
      bus = Bus.FORGE
   )
   public static class ForgeEvents {
      @SubscribeEvent
      public static void onRegisterCommands(RegisterCommandsEvent event) {
         event.getDispatcher()
            .register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("togglesunblock").requires(src -> src.hasPermission(2))).executes(ctx -> {
                  boolean newState = EclipseSunOverlay.EclipseState.toggle();
                  if (((CommandSourceStack)ctx.getSource()).getServer() != null) {
                     ThedullingMod.PACKET_HANDLER.send(PacketDistributor.ALL.noArg(), new EclipseSunOverlay.EclipseSyncMessage(newState));
                  }

                  ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("Eclipse visual mode: " + (newState ? "ON" : "OFF")), true);
                  return 1;
               })
            );
         event.getDispatcher()
            .register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("toggledarksky").requires(src -> src.hasPermission(2))).executes(ctx -> {
                  boolean newState = EclipseSunOverlay.DarkSkyState.toggle();
                  if (((CommandSourceStack)ctx.getSource()).getServer() != null) {
                     ThedullingMod.PACKET_HANDLER.send(PacketDistributor.ALL.noArg(), new EclipseSunOverlay.DarkSkySyncMessage(newState));
                  }

                  ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("Dark daytime sky: " + (newState ? "ON" : "OFF")), true);
                  return 1;
               })
            );
      }
   }
}
