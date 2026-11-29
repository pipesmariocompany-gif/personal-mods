package holofote;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
   public static int linhas = 144;
   public static int amostras = 7;
   public static int niveis = 5;
   public static float dither = 1.0F;
   public static float neblina = 0.12F;
   public static float mancha = 0.35F;
   public static float brilho = 1.2F;
   public static boolean depoisTranslucidos = false;
   public static boolean sombra = true;
   public static boolean recorte = true;
   public static boolean diag = false;
   public static boolean shader = true;
   public static float forcaShader = 1.0F;
   public static float cineResolucao = 0.33F;
   public static int cineAmostras = 8;
   public static int cineSombra = 64;
   public static int cineSombraRes = 256;
   public static int cineSuavizar = 1;
   public static final String[] PRESETS = new String[]{"Rapido", "Equilibrado", "Bonito", "Maximo (export)"};
   private static final float[] P_RES = new float[]{0.33F, 0.5F, 0.66F, 1.0F};
   private static final int[] P_AMOSTRAS = new int[]{8, 16, 32, 64};
   private static final int[] P_SOMBRA = new int[]{64, 128, 192, 256};
   private static final int[] P_SOMBRA_RES = new int[]{256, 256, 512, 1024};
   private static final int[] P_SUAVIZAR = new int[]{1, 2, 2, 3};
   public static final int[] SOMBRA_RES_OPCOES = new int[]{128, 256, 512, 1024};
   public static float abertura = 14.0F;
   public static float alcance = 40.0F;
   public static float[] cor = new float[]{1.0F, 0.91F, 0.75F};
   public static float intensidade = 1.0F;
   public static float suavidade = 0.35F;

   private Config() {
   }

   public static void applyPreset(int var0) {
      if (var0 >= 0 && var0 < PRESETS.length) {
         cineResolucao = P_RES[var0];
         cineAmostras = P_AMOSTRAS[var0];
         cineSombra = P_SOMBRA[var0];
         cineSombraRes = P_SOMBRA_RES[var0];
         cineSuavizar = P_SUAVIZAR[var0];
      }
   }

   public static int currentPreset() {
      for (int var0 = 0; var0 < PRESETS.length; var0++) {
         if (Math.abs(cineResolucao - P_RES[var0]) < 0.005F
            && cineAmostras == P_AMOSTRAS[var0]
            && cineSombra == P_SOMBRA[var0]
            && cineSombraRes == P_SOMBRA_RES[var0]
            && cineSuavizar == P_SUAVIZAR[var0]) {
            return var0;
         }
      }

      return -1;
   }

   private static int snapSombraRes(int var0) {
      int var1 = SOMBRA_RES_OPCOES[0];

      for (int var5 : SOMBRA_RES_OPCOES) {
         if (Math.abs(var5 - var0) < Math.abs(var1 - var0)) {
            var1 = var5;
         }
      }

      return var1;
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("holofote-0.7.properties");
   }

   public static void load() {
      Path var0 = file();
      Properties var1 = new Properties();
      if (Files.exists(var0)) {
         try (BufferedReader var2 = Files.newBufferedReader(var0, StandardCharsets.UTF_8)) {
            var1.load(var2);
         } catch (IOException var7) {
            HolofoteClient.LOG.warn("[holofote] nao li {}", var0, var7);
         }
      }

      linhas = clamp(intOf(var1, "linhas", linhas), 60, 2160);
      amostras = clamp(intOf(var1, "amostras", amostras), 1, 64);
      niveis = clamp(intOf(var1, "niveis", niveis), 0, 64);
      dither = clampF(floatOf(var1, "dither", dither), 0.0F, 1.0F);
      neblina = clampF(floatOf(var1, "neblina", neblina), 0.0F, 2.0F);
      mancha = clampF(floatOf(var1, "mancha", mancha), 0.0F, 4.0F);
      brilho = clampF(floatOf(var1, "brilho", brilho), 0.0F, 10.0F);
      sombra = !"0".equals(var1.getProperty("sombra", sombra ? "1" : "0").trim());
      recorte = !"0".equals(var1.getProperty("recorte", recorte ? "1" : "0").trim());
      diag = "1".equals(var1.getProperty("diag", diag ? "1" : "0").trim());
      shader = !"0".equals(var1.getProperty("shader", shader ? "1" : "0").trim());
      forcaShader = clampF(floatOf(var1, "forcaShader", forcaShader), 0.0F, 10.0F);
      cineResolucao = clampF(floatOf(var1, "cineResolucao", cineResolucao), 0.25F, 1.0F);
      cineAmostras = clamp(intOf(var1, "cineAmostras", cineAmostras), 4, 128);
      cineSombra = clamp(intOf(var1, "cineSombra", cineSombra), 0, 256);
      cineSombraRes = snapSombraRes(intOf(var1, "cineSombraRes", cineSombraRes));
      cineSuavizar = clamp(intOf(var1, "cineSuavizar", cineSuavizar), 0, 4);
      depoisTranslucidos = "translucidos".equalsIgnoreCase(var1.getProperty("momento", depoisTranslucidos ? "translucidos" : "solidos").trim());
      abertura = clampF(floatOf(var1, "abertura", abertura), 1.0F, 80.0F);
      alcance = clampF(floatOf(var1, "alcance", alcance), 2.0F, 256.0F);
      cor = colorOf(var1.getProperty("cor"), cor);
      intensidade = clampF(floatOf(var1, "intensidade", intensidade), 0.0F, 20.0F);
      suavidade = clampF(floatOf(var1, "suavidade", suavidade), 0.0F, 1.0F);
      if (!Files.exists(var0)) {
         save();
      }
   }

   public static void saveNow() {
      save();
   }

   private static void save() {
      Path var0 = file();

      try {
         Files.createDirectories(var0.getParent());

         try (BufferedWriter var1 = Files.newBufferedWriter(var0, StandardCharsets.UTF_8)) {
            var1.write("# Holofote - ajustes. Salve e aperte F8 no jogo pra recarregar.\n");
            var1.write("# --- visual (vale pra todos os holofotes)\n");
            var1.write("# linhas: altura da luz em pixels grossos (menor = pixel maior). 144 ~ PSX\n");
            var1.write("linhas=" + linhas + "\n");
            var1.write("# amostras: amostras por feixe (poucas = degraus no feixe)\n");
            var1.write("amostras=" + amostras + "\n");
            var1.write("# niveis: cores por canal na posterizacao (0 desliga)\n");
            var1.write("niveis=" + niveis + "\n");
            var1.write("# dither: forca do padrao de grade (0..1)\n");
            var1.write("dither=" + fmt(dither) + "\n");
            var1.write("# neblina: brilho do feixe no ar\n");
            var1.write("neblina=" + fmt(neblina) + "\n");
            var1.write("# mancha: brilho da luz onde o cone bate\n");
            var1.write("mancha=" + fmt(mancha) + "\n");
            var1.write("# brilho: brilho da lampada\n");
            var1.write("brilho=" + fmt(brilho) + "\n");
            var1.write("# sombra: 1 = blocos solidos bloqueiam a luz, 0 = luz atravessa tudo\n");
            var1.write("sombra=" + (sombra ? 1 : 0) + "\n");
            var1.write("# recorte: 1 = entidades e livros dentro/atras do feixe ficam limpos (sem rabisco), 0 = luz por cima de tudo\n");
            var1.write("recorte=" + (recorte ? 1 : 0) + "\n");
            var1.write("# diag: 1 = escreve diagnostico no log a cada F8 (le pixels da GPU, so pra investigar), 0 = desligado\n");
            var1.write("diag=" + (diag ? 1 : 0) + "\n");
            var1.write("# --- com shaderpack do Iris (BSL etc.) ligado o holofote vanilla desliga e entra o holofote shader\n");
            var1.write("# shader: 1 = holofote shader (luz por cima da imagem do shaderpack), 0 = sem luz com shader\n");
            var1.write("shader=" + (shader ? 1 : 0) + "\n");
            var1.write("# forcaShader: multiplica o brilho da luz so com shader ligado\n");
            var1.write("forcaShader=" + fmt(forcaShader) + "\n");
            var1.write("# qualidade do holofote shader (estilo Cinema; tambem no popup do keyframe do Flashback). Mais alto = mais bonito e mais lento\n");
            var1.write("# cineResolucao: resolucao da luz, fracao da altura da tela (0.25 a 1)\n");
            var1.write("cineResolucao=" + fmt(cineResolucao) + "\n");
            var1.write("# cineAmostras: amostras por feixe (4 a 128)\n");
            var1.write("cineAmostras=" + cineAmostras + "\n");
            var1.write(
               "# cineSombra: ciclos de sombra = blocos que a sombra anda a partir da lampada (0 = sem sombra, ate 256; a grade de blocos tem no maximo 128 por eixo)\n"
            );
            var1.write("cineSombra=" + cineSombra + "\n");
            var1.write("# cineSombraRes: pixels por lado do mapa de sombra (128, 256, 512, 1024)\n");
            var1.write("cineSombraRes=" + cineSombraRes + "\n");
            var1.write("# cineSuavizar: ciclos de suavizacao (0 a 4)\n");
            var1.write("cineSuavizar=" + cineSuavizar + "\n");
            var1.write("# momento: solidos (agua/vidro ficam por cima da luz) ou translucidos (luz por cima de tudo); precisa reiniciar\n");
            var1.write("momento=" + (depoisTranslucidos ? "translucidos" : "solidos") + "\n");
            var1.write("# --- holofote de teste (F8 coloca/move na sua visao, Shift+F8 apaga)\n");
            var1.write("abertura=" + fmt(abertura) + "\n");
            var1.write("alcance=" + fmt(alcance) + "\n");
            var1.write("cor=" + String.format(Locale.ROOT, "%02X%02X%02X", (int)(cor[0] * 255.0F), (int)(cor[1] * 255.0F), (int)(cor[2] * 255.0F)) + "\n");
            var1.write("intensidade=" + fmt(intensidade) + "\n");
            var1.write("# suavidade: borda do cone (0 = seca, 1 = degrade ate o centro)\n");
            var1.write("suavidade=" + fmt(suavidade) + "\n");
         }
      } catch (IOException var6) {
         HolofoteClient.LOG.warn("[holofote] nao salvei {}", var0, var6);
      }
   }

   private static String fmt(float var0) {
      return String.format(Locale.ROOT, "%.3f", var0);
   }

   private static int intOf(Properties var0, String var1, int var2) {
      try {
         String var3 = var0.getProperty(var1);
         return var3 == null ? var2 : Integer.parseInt(var3.trim());
      } catch (NumberFormatException var4) {
         return var2;
      }
   }

   private static float floatOf(Properties var0, String var1, float var2) {
      try {
         String var3 = var0.getProperty(var1);
         return var3 == null ? var2 : Float.parseFloat(var3.trim().replace(',', '.'));
      } catch (NumberFormatException var4) {
         return var2;
      }
   }

   private static float[] colorOf(String var0, float[] var1) {
      if (var0 == null) {
         return var1;
      } else {
         String var2 = var0.trim().replace("#", "");
         if (var2.length() != 6) {
            return var1;
         } else {
            try {
               int var3 = Integer.parseInt(var2, 16);
               return new float[]{(var3 >> 16 & 0xFF) / 255.0F, (var3 >> 8 & 0xFF) / 255.0F, (var3 & 0xFF) / 255.0F};
            } catch (NumberFormatException var4) {
               return var1;
            }
         }
      }
   }

   private static int clamp(int var0, int var1, int var2) {
      return Math.max(var1, Math.min(var2, var0));
   }

   private static float clampF(float var0, float var1, float var2) {
      return Float.isNaN(var0) ? var1 : Math.max(var1, Math.min(var2, var0));
   }
}
