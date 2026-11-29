package holofote;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.loader.api.FabricLoader;

public final class Backups {
   private static boolean logged;

   private Backups() {
   }

   public static void afterSave(Path var0) {
      try {
         if (var0 == null || !Files.exists(var0)) {
            return;
         }

         String var1 = Files.readString(var0, StandardCharsets.UTF_8);
         if (!var1.contains("\"HOLOFOTE\"")) {
            return;
         }

         Path var2 = FabricLoader.getInstance().getConfigDir().resolve("holofote").resolve("backups");
         Files.createDirectories(var2);
         String var3 = var0.getFileName().toString();
         Path var4 = var2.resolve(var3);
         if (Files.exists(var4)) {
            Files.move(var4, var2.resolve(var3 + ".1"), StandardCopyOption.REPLACE_EXISTING);
         }

         Files.writeString(var4, var1, StandardCharsets.UTF_8);
         if (!logged) {
            logged = true;
            HolofoteClient.LOG.info("[holofote] copia de seguranca do projeto em {}", var4);
         }
      } catch (Throwable var5) {
         HolofoteClient.LOG.warn("[holofote] nao consegui fazer a copia de seguranca de {}: {}", var0, var5.toString());
      }
   }
}
