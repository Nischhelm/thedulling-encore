package net.mcreator.thedulling;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;

public final class LocalSystemNameHelper {
   private static String cachedPrettyName = null;
   private static boolean cachedPrettyNameResolved = false;

   private LocalSystemNameHelper() {
   }

   public static Optional<String> getLocalSystemNameForMinecraftUsername(String minecraftUsername) {
      if (minecraftUsername == null || minecraftUsername.isBlank()) {
         return Optional.empty();
      } else {
         return FMLEnvironment.dist != Dist.CLIENT
            ? Optional.empty()
            : LocalSystemNameHelper.ClientOnly.getLocalSystemNameForMinecraftUsername(minecraftUsername);
      }
   }

   public static String getLocalSystemNameForMinecraftUsernameOrDefault(String minecraftUsername, String fallback) {
      return getLocalSystemNameForMinecraftUsername(minecraftUsername).orElse(fallback);
   }

   public static Optional<String> getPrettyLocalNameForMinecraftUsername(String minecraftUsername) {
      if (minecraftUsername == null || minecraftUsername.isBlank()) {
         return Optional.empty();
      } else {
         return FMLEnvironment.dist != Dist.CLIENT
            ? Optional.empty()
            : LocalSystemNameHelper.ClientOnly.getPrettyLocalNameForMinecraftUsername(minecraftUsername);
      }
   }

   public static String getPrettyLocalNameForMinecraftUsernameOrDefault(String minecraftUsername, String fallback) {
      return getPrettyLocalNameForMinecraftUsername(minecraftUsername).orElse(fallback);
   }

   private static String getCachedPrettyName() {
      if (cachedPrettyNameResolved) {
         return cachedPrettyName;
      } else {
         cachedPrettyNameResolved = true;
         String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
         if (os.contains("win")) {
            cachedPrettyName = queryWindowsPrettyName();
         } else if (os.contains("mac")) {
            cachedPrettyName = runCommandAndClean(1800L, "id", "-F");
         } else {
            cachedPrettyName = queryLinuxPrettyName();
         }

         if (!isUsableName(cachedPrettyName)) {
            cachedPrettyName = null;
         }

         return cachedPrettyName;
      }
   }

   private static String queryWindowsPrettyName() {
      String script = "$ErrorActionPreference = 'SilentlyContinue';try {  Add-Type -AssemblyName System.DirectoryServices.AccountManagement;  $p = [System.DirectoryServices.AccountManagement.UserPrincipal]::Current;  if ($p -and -not [string]::IsNullOrWhiteSpace($p.DisplayName)) { $p.DisplayName; exit; }} catch {};try {  $sid = [System.Security.Principal.WindowsIdentity]::GetCurrent().User.Value;  $u = Get-CimInstance Win32_UserAccount -Filter \"SID='$sid'\";  if ($u -and -not [string]::IsNullOrWhiteSpace($u.FullName)) { $u.FullName; exit; }} catch {};try {  $paths = @(    'HKCU:\\Software\\Microsoft\\OneDrive\\Accounts\\Personal',    'HKCU:\\Software\\Microsoft\\OneDrive\\Accounts\\Business1',    'HKCU:\\Software\\Microsoft\\OneDrive\\Accounts\\Business2'  );  foreach ($path in $paths) {    if (Test-Path $path) {      $v = Get-ItemProperty -Path $path;      foreach ($key in @('DisplayName','UserName')) {        $name = $v.$key;        if ($name -and -not [string]::IsNullOrWhiteSpace($name)) { $name; exit; }      }    }  }} catch {};";
      return runCommandAndClean(2500L, "powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-Command", script);
   }

   private static String queryLinuxPrettyName() {
      String username = System.getProperty("user.name");
      if (!isUsableName(username)) {
         return null;
      } else {
         String passwdLine = runCommandRaw(1800L, "getent", "passwd", username);
         if (passwdLine != null && !passwdLine.isBlank()) {
            String[] parts = passwdLine.split(":");
            if (parts.length < 5) {
               return null;
            } else {
               String gecos = parts[4];
               if (gecos != null && !gecos.isBlank()) {
                  String firstPart = gecos.split(",", 2)[0];
                  return cleanDisplayName(firstPart);
               } else {
                  return null;
               }
            }
         } else {
            return null;
         }
      }
   }

   private static String runCommandAndClean(long timeoutMillis, String... command) {
      return cleanDisplayName(runCommandRaw(timeoutMillis, command));
   }

   private static String runCommandRaw(long timeoutMillis, String... command) {
      Process process = null;

      Object var20;
      try {
         ProcessBuilder builder = new ProcessBuilder(command);
         builder.redirectErrorStream(true);
         process = builder.start();
         boolean finished = process.waitFor(timeoutMillis, TimeUnit.MILLISECONDS);
         if (!finished) {
            process.destroyForcibly();
            return null;
         }

         try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line = reader.readLine();
            if (line != null) {
               return line.trim();
            }

            var20 = null;
         }
      } catch (Exception var16) {
         return null;
      } finally {
         if (process != null && process.isAlive()) {
            process.destroyForcibly();
         }
      }

      return (String)var20;
   }

   private static String cleanDisplayName(String raw) {
      if (raw == null) {
         return null;
      } else {
         String name = raw.trim();
         if (name.isEmpty()) {
            return null;
         } else if (name.contains("@")) {
            return null;
         } else {
            int dashIndex = name.indexOf(" - ");
            if (dashIndex > 0) {
               name = name.substring(0, dashIndex).trim();
            }

            String[] words = name.split("\\s+");
            if (words.length > 0 && !words[0].isBlank()) {
               name = words[0].trim();
            }

            name = name.replaceAll("[^\\p{L}\\p{N}_\\-']", "");
            if (name.isBlank()) {
               return null;
            } else {
               if (name.length() > 32) {
                  name = name.substring(0, 32);
               }

               return capitalizeFirstLetter(name);
            }
         }
      }
   }

   private static String capitalizeFirstLetter(String name) {
      if (name != null && !name.isBlank()) {
         return name.length() == 1 ? name.toUpperCase(Locale.ROOT) : name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
      } else {
         return name;
      }
   }

   private static boolean isUsableName(String name) {
      return name != null && !name.isBlank();
   }

   private static final class ClientOnly {
      private static Optional<String> getLocalSystemNameForMinecraftUsername(String minecraftUsername) {
         Minecraft mc = Minecraft.getInstance();
         if (mc != null && mc.getUser() != null) {
            String localMinecraftUsername = mc.getUser().getName();
            if (localMinecraftUsername != null && localMinecraftUsername.equalsIgnoreCase(minecraftUsername)) {
               String systemName = System.getProperty("user.name");
               return systemName != null && !systemName.isBlank() ? Optional.of(systemName.trim()) : Optional.empty();
            } else {
               return Optional.empty();
            }
         } else {
            return Optional.empty();
         }
      }

      private static Optional<String> getPrettyLocalNameForMinecraftUsername(String minecraftUsername) {
         Minecraft mc = Minecraft.getInstance();
         if (mc != null && mc.getUser() != null) {
            String localMinecraftUsername = mc.getUser().getName();
            if (localMinecraftUsername != null && localMinecraftUsername.equalsIgnoreCase(minecraftUsername)) {
               String prettyName = LocalSystemNameHelper.getCachedPrettyName();
               if (LocalSystemNameHelper.isUsableName(prettyName)) {
                  return Optional.of(prettyName);
               } else {
                  String systemName = System.getProperty("user.name");
                  return LocalSystemNameHelper.isUsableName(systemName) ? Optional.of(LocalSystemNameHelper.cleanDisplayName(systemName)) : Optional.empty();
               }
            } else {
               return Optional.empty();
            }
         } else {
            return Optional.empty();
         }
      }
   }
}
