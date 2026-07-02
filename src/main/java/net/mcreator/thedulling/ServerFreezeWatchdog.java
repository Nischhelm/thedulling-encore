package net.mcreator.thedulling;

import java.lang.Thread.State;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class ServerFreezeWatchdog {
   private static volatile Thread serverThread = null;
   private static volatile long lastServerTickNanos = System.nanoTime();
   private static volatile long lastServerTickGameTime = 0L;
   private static volatile boolean running = false;
   private static volatile boolean insideServerTick = false;
   private static volatile boolean lastObservedLogsEnabled = false;
   private static Thread watchdogThread = null;
   private static final long WARN_AFTER_MS = 5000L;
   private static final long REPEAT_EVERY_MS = 5000L;
   private static final long SAMPLE_EVERY_MS = 100L;
   private static final long RESET_HOTSPOTS_AFTER_MS = 60000L;
   private static volatile long lastWarnNanos = 0L;
   private static volatile long lastHotspotResetNanos = System.nanoTime();
   private static final Object HOTSPOT_LOCK = new Object();
   private static final Map<String, Long> topDullingMethodSamples = new HashMap<>();
   private static final Map<String, Long> allDullingFrameSamples = new HashMap<>();
   private static final Map<String, Long> topAnyMethodSamples = new HashMap<>();
   private static long totalUsefulSamples = 0L;
   private static long totalIdleSamples = 0L;
   private static long totalEmptySamples = 0L;

   private ServerFreezeWatchdog() {
   }

   @SubscribeEvent
   public static void onServerStarted(ServerStartedEvent event) {
      serverThread = Thread.currentThread();
      lastServerTickNanos = System.nanoTime();
      lastWarnNanos = 0L;
      lastHotspotResetNanos = System.nanoTime();
      lastServerTickGameTime = 0L;
      insideServerTick = false;
      lastObservedLogsEnabled = false;
      running = true;
      clearHotspots();
      if (watchdogThread == null || !watchdogThread.isAlive()) {
         watchdogThread = new Thread(ServerFreezeWatchdog::watchdogLoop, "TheDulling-ServerFreezeWatchdog");
         watchdogThread.setDaemon(true);
         watchdogThread.start();
      }
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent event) {
      running = false;
      insideServerTick = false;
      lastObservedLogsEnabled = false;
      serverThread = null;
      clearHotspots();
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      serverThread = Thread.currentThread();
      if (event.phase == Phase.START) {
         insideServerTick = true;
         lastServerTickNanos = System.nanoTime();
         lastServerTickGameTime++;
      } else if (event.phase == Phase.END) {
         insideServerTick = false;
      }
   }

   private static void watchdogLoop() {
      while (true) {
         try {
            Thread.sleep(100L);
         } catch (InterruptedException var10) {
         }

         if (running) {
            long now = System.nanoTime();
            if (!DullingLogsCommand.logsEnabled()) {
               if (lastObservedLogsEnabled) {
                  lastObservedLogsEnabled = false;
                  lastWarnNanos = 0L;
                  lastHotspotResetNanos = now;
                  clearHotspots();
               }
            } else {
               if (!lastObservedLogsEnabled) {
                  lastObservedLogsEnabled = true;
                  lastWarnNanos = 0L;
                  lastHotspotResetNanos = now;
                  lastServerTickNanos = now;
                  clearHotspots();
                  System.out.println("[TheDulling Watchdog] Enabled.");
               }

               Thread thread = serverThread;
               if (thread != null) {
                  long stalledMs = (now - lastServerTickNanos) / 1000000L;
                  StackTraceElement[] stack = thread.getStackTrace();
                  State state = thread.getState();
                  boolean idleWait = isIdleWaitStack(state, stack);
                  sampleServerThreadStack(state, stack, idleWait);
                  if ((now - lastHotspotResetNanos) / 1000000L >= 60000L) {
                     clearHotspots();
                     lastHotspotResetNanos = now;
                  }

                  if (stalledMs >= 5000L) {
                     long sinceLastWarnMs = (now - lastWarnNanos) / 1000000L;
                     if (lastWarnNanos == 0L || sinceLastWarnMs >= 5000L) {
                        lastWarnNanos = now;
                        if (idleWait) {
                           printIdleFalsePositiveReport(stalledMs, state, stack);
                        } else {
                           printStallReport(stalledMs, state, stack);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void sampleServerThreadStack(State state, StackTraceElement[] stack, boolean idleWait) {
      if (stack == null || stack.length == 0) {
         synchronized (HOTSPOT_LOCK) {
            totalEmptySamples++;
         }
      } else if (idleWait) {
         synchronized (HOTSPOT_LOCK) {
            totalIdleSamples++;
         }
      } else {
         long now = System.nanoTime();
         long sinceTickMs = (now - lastServerTickNanos) / 1000000L;
         if (insideServerTick || sinceTickMs >= 50L) {
            String topAny = firstUsefulFrame(stack);
            String topDulling = firstDullingFrame(stack);
            List<String> allDulling = allDullingFrames(stack);
            synchronized (HOTSPOT_LOCK) {
               totalUsefulSamples++;
               if (topAny != null) {
                  add(topAnyMethodSamples, topAny);
               }

               if (topDulling != null) {
                  add(topDullingMethodSamples, topDulling);
               }

               for (String frame : allDulling) {
                  add(allDullingFrameSamples, frame);
               }
            }
         }
      }
   }

   private static void printIdleFalsePositiveReport(long stalledMs, State state, StackTraceElement[] stack) {
      System.err.println();
      System.err.println("============================================================");
      System.err.println("[TheDulling Watchdog] SERVER HEARTBEAT PAUSED, BUT THREAD LOOKS IDLE");
      System.err.println("[TheDulling Watchdog] Stalled for: " + stalledMs + " ms");
      System.err.println("[TheDulling Watchdog] Heartbeat tick count: " + lastServerTickGameTime);
      System.err.println("[TheDulling Watchdog] Server thread state: " + state);
      System.err.println("[TheDulling Watchdog] Diagnosis:");
      System.err.println("[TheDulling Watchdog] Server thread stack:");
      System.err.println(formatStack(stack));
      System.err.println("============================================================");
      System.err.println();
   }

   private static void printStallReport(long stalledMs, State state, StackTraceElement[] stack) {
      System.err.println();
      System.err.println("============================================================");
      System.err.println("[TheDulling Watchdog] SERVER THREAD APPEARS STALLED");
      System.err.println("[TheDulling Watchdog] Stalled for: " + stalledMs + " ms");
      System.err.println("[TheDulling Watchdog] Heartbeat tick count: " + lastServerTickGameTime);
      System.err.println("[TheDulling Watchdog] Server thread state: " + state);
      System.err.println("[TheDulling Watchdog] Inside server tick: " + insideServerTick);
      System.err.println();
      System.err.println("[TheDulling Watchdog] Current server thread stack:");
      System.err.println(formatStack(stack));
      System.err.println();
      System.err.println(formatHotspotReport());
      System.err.println("============================================================");
      System.err.println();
      clearHotspots();
      lastHotspotResetNanos = System.nanoTime();
   }

   private static String formatHotspotReport() {
      StringBuilder out = new StringBuilder();
      Map<String, Long> topDullingCopy;
      Map<String, Long> allDullingCopy;
      Map<String, Long> topAnyCopy;
      long useful;
      long idle;
      long empty;
      synchronized (HOTSPOT_LOCK) {
         topDullingCopy = new HashMap<>(topDullingMethodSamples);
         allDullingCopy = new HashMap<>(allDullingFrameSamples);
         topAnyCopy = new HashMap<>(topAnyMethodSamples);
         useful = totalUsefulSamples;
         idle = totalIdleSamples;
         empty = totalEmptySamples;
      }

      out.append("[TheDulling Watchdog] Sampling profiler window:\n");
      out.append("    useful samples: ").append(useful).append("\n");
      out.append("    idle samples ignored: ").append(idle).append("\n");
      out.append("    empty samples: ").append(empty).append("\n");
      if (useful <= 0L) {
         out.append("[TheDulling Watchdog] No useful samples collected. This usually means the thread was idle/waiting, not working.\n");
         return out.toString();
      } else {
         out.append("\n");
         out.append("[TheDulling Watchdog] Top Dulling methods by first Dulling frame:\n");
         out.append(formatTopMap(topDullingCopy, useful, 12));
         out.append("\n");
         out.append("[TheDulling Watchdog] Top Dulling methods anywhere in sampled stacks:\n");
         out.append(formatTopMap(allDullingCopy, useful, 12));
         out.append("\n");
         out.append("[TheDulling Watchdog] Top general server-thread frames:\n");
         out.append(formatTopMap(topAnyCopy, useful, 12));
         return out.toString();
      }
   }

   private static String formatTopMap(Map<String, Long> map, long totalSamples, int limit) {
      return map.isEmpty()
         ? "    <none>\n"
         : map.entrySet().stream().sorted(Entry.comparingByValue(Comparator.reverseOrder())).limit((long)limit).map(entry -> {
            double percent = totalSamples <= 0L ? 0.0 : (double)entry.getValue().longValue() * 100.0 / (double)totalSamples;
            return String.format("    %6.2f%%  %5d samples  %s", percent, entry.getValue(), entry.getKey());
         }).collect(Collectors.joining("\n", "", "\n"));
   }

   private static void clearHotspots() {
      synchronized (HOTSPOT_LOCK) {
         topDullingMethodSamples.clear();
         allDullingFrameSamples.clear();
         topAnyMethodSamples.clear();
         totalUsefulSamples = 0L;
         totalIdleSamples = 0L;
         totalEmptySamples = 0L;
      }
   }

   private static void add(Map<String, Long> map, String key) {
      map.put(key, map.getOrDefault(key, 0L) + 1L);
   }

   private static boolean isIdleWaitStack(State state, StackTraceElement[] stack) {
      if (state != State.TIMED_WAITING && state != State.WAITING) {
         return false;
      } else {
         boolean hasPark = false;
         boolean hasWaitUntilNextTick = false;
         boolean hasWaitForTasks = false;

         for (StackTraceElement e : stack) {
            String cls = e.getClassName();
            String method = e.getMethodName();
            if ("java.util.concurrent.locks.LockSupport".equals(cls) && method.startsWith("park")) {
               hasPark = true;
            }

            if ("net.minecraft.server.MinecraftServer".equals(cls) && "waitUntilNextTick".equals(method)) {
               hasWaitUntilNextTick = true;
            }

            if ("net.minecraft.util.thread.BlockableEventLoop".equals(cls) && "waitForTasks".equals(method)) {
               hasWaitForTasks = true;
            }
         }

         return hasPark && (hasWaitUntilNextTick || hasWaitForTasks);
      }
   }

   private static String firstDullingFrame(StackTraceElement[] stack) {
      for (StackTraceElement e : stack) {
         if (isDullingFrame(e) && !isProfilerFrame(e)) {
            return simpleFrame(e);
         }
      }

      return null;
   }

   private static List<String> allDullingFrames(StackTraceElement[] stack) {
      List<String> result = new ArrayList<>();

      for (StackTraceElement e : stack) {
         if (isDullingFrame(e) && !isProfilerFrame(e)) {
            String frame = simpleFrame(e);
            if (!result.contains(frame)) {
               result.add(frame);
            }
         }
      }

      return result;
   }

   private static String firstUsefulFrame(StackTraceElement[] stack) {
      for (StackTraceElement e : stack) {
         if (!isProfilerFrame(e)) {
            String cls = e.getClassName();
            if (!cls.startsWith("java.lang.Thread") && !cls.startsWith("java.util.concurrent.locks.LockSupport") && !cls.startsWith("jdk.internal.misc.Unsafe")
               )
             {
               return simpleFrame(e);
            }
         }
      }

      return null;
   }

   private static boolean isDullingFrame(StackTraceElement e) {
      String cls = e.getClassName();
      return cls.startsWith("net.mcreator.thedulling.") || cls.startsWith("net.mcreator.thedullingmixin.");
   }

   private static boolean isProfilerFrame(StackTraceElement e) {
      String cls = e.getClassName();
      return cls.equals(ServerFreezeWatchdog.class.getName()) || cls.contains("ServerFreezeWatchdog") || cls.contains("Watchdog") || cls.contains("Profiler");
   }

   private static String simpleFrame(StackTraceElement e) {
      String cls = e.getClassName();
      int lastDot = cls.lastIndexOf(46);
      String simpleClass = lastDot >= 0 ? cls.substring(lastDot + 1) : cls;
      return cls + "#" + e.getMethodName() + "(" + simpleClass + ".java:" + e.getLineNumber() + ")";
   }

   private static String formatStack(StackTraceElement[] stack) {
      return stack != null && stack.length != 0 ? Arrays.stream(stack).map(e -> "    at " + e).collect(Collectors.joining("\n")) : "    <empty stack>";
   }
}
