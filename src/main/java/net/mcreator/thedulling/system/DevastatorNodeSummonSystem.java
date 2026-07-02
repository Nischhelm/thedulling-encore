package net.mcreator.thedulling.system;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.Map.Entry;
import net.mcreator.thedulling.ScreenShakeS2CPacket;
import net.mcreator.thedulling.ThedullingMod;
import net.mcreator.thedulling.block.DevastatorNodeBlock;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Display.BlockDisplay;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class DevastatorNodeSummonSystem {
   private static final ResourceLocation EYE_PARTICLE_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "eye");
   private static final int DURATION_TICKS = 200;
   private static final int ROAR_TICK = 60;
   private static final int NODE_MOVE_TICKS = 40;
   private static final double RADIUS = 32.0;
   private static final double RADIUS_SQR = 1024.0;
   private static final float SHAKE_INTENSITY = 1.8F;
   private static final Map<DevastatorNodeSummonSystem.Key, DevastatorNodeSummonSystem.Summon> ACTIVE = new HashMap<>();

   private DevastatorNodeSummonSystem() {
   }

   public static boolean tryStart(ServerLevel level, BlockPos clickedPos) {
      if (level != null && clickedPos != null) {
         ResourceLocation dim = level.dimension().location();
         long clickedLong = clickedPos.asLong();

         for (Entry<DevastatorNodeSummonSystem.Key, DevastatorNodeSummonSystem.Summon> en : ACTIVE.entrySet()) {
            if (Objects.equals(en.getKey().dim(), dim)) {
               DevastatorNodeSummonSystem.Summon s = en.getValue();
               if (s.originPosLong == clickedLong || s.currentPosLong == clickedLong) {
                  return false;
               }
            }
         }

         long now = level.getGameTime();
         DevastatorNodeSummonSystem.Summon s = new DevastatorNodeSummonSystem.Summon(now, clickedLong);
         DevastatorNodeSummonSystem.Key key = new DevastatorNodeSummonSystem.Key(dim, s.originPosLong);
         ACTIVE.put(key, s);
         playModSound(level, clickedPos, "thedulling:rumble", 5.0F, 1.0F);
         beginNodeMove(level, s, -1);

         for (ServerPlayer sp : level.players()) {
            if (sp != null && sp.distanceToSqr((double)clickedPos.getX() + 0.5, (double)clickedPos.getY() + 0.5, (double)clickedPos.getZ() + 0.5) <= 1024.0) {
               sp.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200, 0, false, false));
               ThedullingMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> sp), new ScreenShakeS2CPacket(200, 1.8F));
            }
         }

         return true;
      } else {
         return false;
      }
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent e) {
      if (e.phase == Phase.END) {
         if (e.level instanceof ServerLevel level) {
            ResourceLocation var13 = level.dimension().location();
            long now = level.getGameTime();
            Iterator it = ACTIVE.entrySet().iterator();

            while (it.hasNext()) {
               Entry<DevastatorNodeSummonSystem.Key, DevastatorNodeSummonSystem.Summon> en = (Entry<DevastatorNodeSummonSystem.Key, DevastatorNodeSummonSystem.Summon>)it.next();
               DevastatorNodeSummonSystem.Key key = en.getKey();
               if (Objects.equals(key.dim(), var13)) {
                  DevastatorNodeSummonSystem.Summon s = en.getValue();
                  BlockPos originPos = BlockPos.of(s.originPosLong);
                  if (s.moveDir != 0) {
                     tickNodeMove(level, s, now);
                  } else {
                     BlockPos curPos = BlockPos.of(s.currentPosLong);
                     Block b = level.getBlockState(curPos).getBlock();
                     if (!(b instanceof DevastatorNodeBlock)) {
                        it.remove();
                        continue;
                     }
                  }

                  if (s.returning && s.moveDir == 0 && s.currentPosLong == s.originPosLong) {
                     it.remove();
                  } else {
                     int elapsed = (int)(now - s.startTick);
                     if (elapsed < 0) {
                        elapsed = 0;
                     }

                     if (!s.roarPlayed && elapsed >= 60) {
                        s.roarPlayed = true;
                        playModSound(level, originPos, "thedulling:megalithroar", 1.0F, 0.2F);
                     }

                     if (!s.bossSpawned && elapsed < 200) {
                        spawnHelix(level, originPos, elapsed, 200);
                     } else if (!s.bossSpawned && elapsed >= 200) {
                        s.bossSpawned = true;
                        visualExplosion(level, originPos);
                        BlockPos nodePos = BlockPos.of(s.currentPosLong);
                        UUID uuid = spawnDevastator(level, nodePos);
                        s.bossUuid = uuid;
                        s.nextBossCheckTick = now + 20L;
                     } else if (s.bossSpawned && !s.returning && s.bossUuid != null && now >= s.nextBossCheckTick) {
                        s.nextBossCheckTick = now + 20L;
                        Entity boss = level.getEntity(s.bossUuid);
                        boolean accessible = boss != null && boss.isAlive() && !boss.isRemoved();
                        if (!accessible) {
                           s.returning = true;
                           s.bossUuid = null;
                           beginNodeMove(level, s, 1);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void beginNodeMove(ServerLevel level, DevastatorNodeSummonSystem.Summon s, int dir) {
      if (s.moveDir == 0) {
         BlockPos from = BlockPos.of(s.currentPosLong);
         BlockPos to = dir < 0 ? from.below() : BlockPos.of(s.originPosLong);
         BlockState st = level.getBlockState(from);
         if (!(st.getBlock() instanceof DevastatorNodeBlock)) {
            st = ((Block)ThedullingModBlocks.DEVASTATOR_NODE.get()).defaultBlockState();
         }

         level.setBlock(from, Blocks.AIR.defaultBlockState(), 3);
         BlockDisplay bd = spawnNodeDisplay(level, from, st);
         if (bd == null) {
            level.setBlock(to, st, 3);
            s.currentPosLong = to.asLong();
         } else {
            long now = level.getGameTime();
            s.moveDir = dir;
            s.moveStartTick = now;
            s.moveFromLong = from.asLong();
            s.moveToLong = to.asLong();
            s.displayUuid = bd.getUUID();
            s.nodeState = st;
            s.moveX = (double)from.getX() + 0.5;
            s.moveZ = (double)from.getZ() + 0.5;
            s.yStart = (double)from.getY();
            s.yEnd = (double)to.getY();
         }
      }
   }

   private static void tickNodeMove(ServerLevel level, DevastatorNodeSummonSystem.Summon s, long now) {
      int t = (int)(now - s.moveStartTick);
      float a = Mth.clamp((float)t / 40.0F, 0.0F, 1.0F);
      Entity ent = s.displayUuid != null ? level.getEntity(s.displayUuid) : null;
      if (ent instanceof BlockDisplay bd) {
         double y = (double)Mth.lerp(a, (float)s.yStart, (float)s.yEnd);
         bd.setPos(s.moveX, y, s.moveZ);
      }

      if (t >= 40) {
         if (ent instanceof BlockDisplay bd) {
            bd.discard();
         }

         BlockPos to = BlockPos.of(s.moveToLong);
         BlockState st = s.nodeState != null ? s.nodeState : ((Block)ThedullingModBlocks.DEVASTATOR_NODE.get()).defaultBlockState();
         level.setBlock(to, st, 3);
         s.currentPosLong = to.asLong();
         s.moveDir = 0;
         s.displayUuid = null;
         s.nodeState = null;
      }
   }

   private static BlockDisplay spawnNodeDisplay(ServerLevel level, BlockPos from, BlockState state) {
      CompoundTag entityTag = new CompoundTag();
      entityTag.putString("id", "minecraft:block_display");
      entityTag.put("block_state", NbtUtils.writeBlockState(state));
      entityTag.put("transformation", makeTransformTag(-0.5F, 0.0F, -0.5F, 1.0F, 1.0F, 1.0F));
      entityTag.putInt("interpolation_duration", 0);
      entityTag.putInt("start_interpolation", 0);
      entityTag.putFloat("view_range", 64.0F);
      entityTag.putFloat("shadow_radius", 0.0F);
      entityTag.putFloat("shadow_strength", 0.0F);
      if (EntityType.loadEntityRecursive(entityTag, level, ent -> {
         ent.moveTo((double)from.getX() + 0.5, (double)from.getY(), (double)from.getZ() + 0.5, 0.0F, 0.0F);
         return ent;
      }) instanceof BlockDisplay bd) {
         level.addFreshEntity(bd);
         return bd;
      } else {
         return null;
      }
   }

   private static CompoundTag makeTransformTag(float tx, float ty, float tz, float sx, float sy, float sz) {
      CompoundTag t = new CompoundTag();
      t.put("left_rotation", floatList4(0.0F, 0.0F, 0.0F, 1.0F));
      t.put("right_rotation", floatList4(0.0F, 0.0F, 0.0F, 1.0F));
      t.put("translation", floatList3(tx, ty, tz));
      t.put("scale", floatList3(sx, sy, sz));
      return t;
   }

   private static ListTag floatList3(float a, float b, float c) {
      ListTag list = new ListTag();
      list.add(FloatTag.valueOf(a));
      list.add(FloatTag.valueOf(b));
      list.add(FloatTag.valueOf(c));
      return list;
   }

   private static ListTag floatList4(float a, float b, float c, float d) {
      ListTag list = new ListTag();
      list.add(FloatTag.valueOf(a));
      list.add(FloatTag.valueOf(b));
      list.add(FloatTag.valueOf(c));
      list.add(FloatTag.valueOf(d));
      return list;
   }

   private static void spawnHelix(ServerLevel level, BlockPos pos, int elapsed, int total) {
      SimpleParticleType eye = getEyeParticle();
      if (eye != null) {
         if ((elapsed & 1) == 0) {
            double cx = (double)pos.getX() + 0.5;
            double cy = (double)pos.getY() + 0.25;
            double cz = (double)pos.getZ() + 0.5;
            double t = (double)elapsed / (double)total;
            double height = 8.0 * t;
            double y = cy + height;
            double angle = (double)elapsed * 0.35;
            double r = 0.85;
            double x1 = cx + Math.cos(angle) * r;
            double z1 = cz + Math.sin(angle) * r;
            double x2 = cx + Math.cos(angle + Math.PI) * r;
            double z2 = cz + Math.sin(angle + Math.PI) * r;
            level.sendParticles(eye, x1, y, z1, 1, 0.0, 0.0, 0.0, 0.0);
            level.sendParticles(eye, x2, y, z2, 1, 0.0, 0.0, 0.0, 0.0);
         }
      }
   }

   private static void visualExplosion(ServerLevel level, BlockPos pos) {
      double x = (double)pos.getX() + 0.5;
      double y = (double)pos.getY() + 0.5;
      double z = (double)pos.getZ() + 0.5;
      level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y + 0.5, z, 1, 0.0, 0.0, 0.0, 0.0);
      level.sendParticles(ParticleTypes.SMOKE, x, y + 0.5, z, 18, 0.6, 0.4, 0.6, 0.02);
      level.playSound(null, pos, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 4.0F, 1.0F);
   }

   private static UUID spawnDevastator(ServerLevel level, BlockPos nodePos) {
      Entity e = ((EntityType)ThedullingModEntities.DEVASTATOR.get()).create(level);
      if (e == null) {
         return null;
      } else {
         double x = (double)nodePos.getX() + 0.5;
         double y = (double)nodePos.getY() + 8.0;
         double z = (double)nodePos.getZ() + 0.5;
         e.moveTo(x, y, z, level.getRandom().nextFloat() * 360.0F, 0.0F);
         if (e instanceof Mob m) {
            m.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(x, y, z)), MobSpawnType.MOB_SUMMONED, null, null);
         }

         level.addFreshEntity(e);
         return e.getUUID();
      }
   }

   private static SimpleParticleType getEyeParticle() {
      ParticleType<?> t = (ParticleType<?>)ForgeRegistries.PARTICLE_TYPES.getValue(EYE_PARTICLE_ID);
      return t instanceof SimpleParticleType s ? s : null;
   }

   private static void playModSound(ServerLevel level, BlockPos pos, String id, float volume, float pitch) {
      SoundEvent s = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath(id));
      if (s != null) {
         level.playSound(null, pos, s, SoundSource.HOSTILE, volume, pitch);
      }
   }

   private static record Key(ResourceLocation dim, long originPosLong) {
   }

   private static final class Summon {
      final long startTick;
      final long originPosLong;
      long currentPosLong;
      boolean roarPlayed;
      boolean bossSpawned;
      UUID bossUuid;
      int moveDir;
      long moveStartTick;
      long moveFromLong;
      long moveToLong;
      double moveX;
      double moveZ;
      double yStart;
      double yEnd;
      UUID displayUuid;
      BlockState nodeState;
      boolean returning;
      long nextBossCheckTick;

      Summon(long startTick, long originPosLong) {
         this.startTick = startTick;
         this.originPosLong = originPosLong;
         this.currentPosLong = originPosLong;
         this.nextBossCheckTick = startTick;
      }
   }
}
