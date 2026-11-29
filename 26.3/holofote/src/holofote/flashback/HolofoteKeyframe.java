package holofote.flashback;

import com.google.gson.JsonObject;
import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.KeyframeType;
import com.moulberry.flashback.keyframe.change.KeyframeChange;
import com.moulberry.flashback.keyframe.interpolation.InterpolationType;
import holofote.CineRenderer;
import holofote.Config;
import holofote.ShaderMode;
import imgui.moulberry90.ImDrawList;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.type.ImInt;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;

public final class HolofoteKeyframe extends Keyframe {
   public static final String JSON_TYPE = "holofote";
   public double x;
   public double y;
   public double z;
   public float dx = 0.0F;
   public float dy = -1.0F;
   public float dz = 0.0F;
   public float abertura = 14.0F;
   public float alcance = 40.0F;
   public float intensidade = 1.0F;
   public float r = 1.0F;
   public float g = 0.91F;
   public float b = 0.75F;
   public boolean piscar = true;
   public float suavidade = 0.35F;
   public float densidade = 0.5F;
   public float dispersao = 0.45F;
   public float poeira = 0.35F;
   public float halo = 1.0F;
   transient boolean acende = true;

   public HolofoteKeyframe() {
      this.interpolationType(InterpolationType.HOLD);
   }

   public KeyframeType<?> keyframeType() {
      return HolofoteKeyframeType.INSTANCE;
   }

   public Keyframe copy() {
      HolofoteKeyframe var1 = new HolofoteKeyframe();
      var1.x = this.x;
      var1.y = this.y;
      var1.z = this.z;
      var1.dx = this.dx;
      var1.dy = this.dy;
      var1.dz = this.dz;
      var1.abertura = this.abertura;
      var1.alcance = this.alcance;
      var1.intensidade = this.intensidade;
      var1.r = this.r;
      var1.g = this.g;
      var1.b = this.b;
      var1.piscar = this.piscar;
      var1.suavidade = this.suavidade;
      var1.densidade = this.densidade;
      var1.dispersao = this.dispersao;
      var1.poeira = this.poeira;
      var1.halo = this.halo;
      var1.acende = this.acende;
      var1.interpolationType(this.interpolationType());
      return var1;
   }

   public KeyframeChange createChange() {
      return new HolofoteChange(this, 1.0F);
   }

   public KeyframeChange createSmoothInterpolatedChange(Keyframe var1, Keyframe var2, Keyframe var3, float var4, float var5, float var6, float var7, float var8) {
      return this.createChange();
   }

   public KeyframeChange createHermiteInterpolatedChange(Map<Float, Keyframe> var1, float var2) {
      return this.createChange();
   }

   public void renderEditKeyframe(Consumer<Consumer<Keyframe>> var1) {
      if (!this.acende) {
         ImGui.text("Apaga o holofote");
         ImGui.textDisabled("Os ajustes ficam nos keyframes que acendem.");
         renderShaderQuality();
      } else {
         ImGui.text("Acende o holofote");
         float[] var2 = new float[]{this.r, this.g, this.b};
         ImGui.setNextItemWidth(180.0F);
         if (ImGui.colorEdit3("Cor##holofote", var2)) {
            float var3 = var2[0];
            float var4 = var2[1];
            float var5 = var2[2];
            var1.accept(var3x -> {
               if (var3x instanceof HolofoteKeyframe var4x) {
                  var4x.r = var3;
                  var4x.g = var4;
                  var4x.b = var5;
               }
            });
         }

         float[] var6 = new float[]{this.abertura};
         ImGui.setNextItemWidth(180.0F);
         if (ImGui.sliderFloat("Abertura (graus)##holofote", var6, 2.0F, 60.0F)) {
            float var7 = var6[0];
            var1.accept(var1x -> {
               if (var1x instanceof HolofoteKeyframe var2x) {
                  var2x.abertura = var7;
               }
            });
         }

         var6[0] = this.alcance;
         ImGui.setNextItemWidth(180.0F);
         if (ImGui.sliderFloat("Alcance (blocos)##holofote", var6, 4.0F, 160.0F)) {
            float var8 = var6[0];
            var1.accept(var1x -> {
               if (var1x instanceof HolofoteKeyframe var2x) {
                  var2x.alcance = var8;
               }
            });
         }

         var6[0] = this.suavidade;
         ImGui.setNextItemWidth(180.0F);
         if (ImGui.sliderFloat("Suavidade da borda##holofote", var6, 0.0F, 1.0F)) {
            float var9 = var6[0];
            var1.accept(var1x -> {
               if (var1x instanceof HolofoteKeyframe var2x) {
                  var2x.suavidade = var9;
               }
            });
         }

         var6[0] = this.intensidade;
         ImGui.setNextItemWidth(180.0F);
         if (ImGui.sliderFloat("Intensidade##holofote", var6, 0.0F, 4.0F)) {
            float var10 = var6[0];
            var1.accept(var1x -> {
               if (var1x instanceof HolofoteKeyframe var2x) {
                  var2x.intensidade = var10;
               }
            });
         }

         if (ImGui.checkbox("Piscar ao acender##holofote", this.piscar)) {
            boolean var11 = !this.piscar;
            var1.accept(var1x -> {
               if (var1x instanceof HolofoteKeyframe var2x) {
                  var2x.piscar = var11;
               }
            });
         }

         if (ImGui.button("Apontar pela camera##holofote")) {
            HolofoteKeyframe var12 = new HolofoteKeyframe();
            HolofoteKeyframeType.aimFromCamera(var12, Minecraft.getInstance().gameRenderer.mainCamera());
            var1.accept(var1x -> {
               if (var1x instanceof HolofoteKeyframe var2x) {
                  var2x.x = var12.x;
                  var2x.y = var12.y;
                  var2x.z = var12.z;
                  var2x.dx = var12.dx;
                  var2x.dy = var12.dy;
                  var2x.dz = var12.dz;
               }
            });
         }

         ImGui.textDisabled(
            String.format(
               Locale.ROOT,
               "Raiz %d %d %d  direcao %.2f %.2f %.2f",
               (int)Math.floor(this.x),
               (int)Math.floor(this.y),
               (int)Math.floor(this.z),
               this.dx,
               this.dy,
               this.dz
            )
         );
         this.renderShaderLook(var1);
         renderShaderQuality();
      }
   }

   private void renderShaderLook(Consumer<Consumer<Keyframe>> var1) {
      ImGui.separatorText("Holofote shader (cinematografico)");
      ImGui.textDisabled(ShaderMode.packActive() ? "Shaderpack ligado: e esta luz que aparece agora." : "Aparece quando um shaderpack do Iris estiver ligado.");
      float[] var2 = new float[]{this.densidade};
      ImGui.setNextItemWidth(180.0F);
      if (ImGui.sliderFloat("Volume (densidade)##holofote", var2, 0.0F, 2.0F)) {
         float var3 = var2[0];
         var1.accept(var1x -> {
            if (var1x instanceof HolofoteKeyframe var2x) {
               var2x.densidade = var3;
            }
         });
      }

      if (ImGui.isItemHovered()) {
         ImGui.setTooltip("Quanto ar/fumaca tem dentro do feixe. 0 = so a mancha no chao e o halo.");
      }

      var2[0] = this.dispersao;
      ImGui.setNextItemWidth(180.0F);
      if (ImGui.sliderFloat("Dispersao (contra a luz)##holofote", var2, 0.0F, 0.9F)) {
         float var4 = var2[0];
         var1.accept(var1x -> {
            if (var1x instanceof HolofoteKeyframe var2x) {
               var2x.dispersao = var4;
            }
         });
      }

      if (ImGui.isItemHovered()) {
         ImGui.setTooltip("Alto = o feixe brilha muito mais quando a camera olha na direcao da lampada (contraluz).");
      }

      var2[0] = this.poeira;
      ImGui.setNextItemWidth(180.0F);
      if (ImGui.sliderFloat("Poeira no ar##holofote", var2, 0.0F, 1.0F)) {
         float var5 = var2[0];
         var1.accept(var1x -> {
            if (var1x instanceof HolofoteKeyframe var2x) {
               var2x.poeira = var5;
            }
         });
      }

      if (ImGui.isItemHovered()) {
         ImGui.setTooltip("Fumaca fina andando devagar dentro do feixe. 0 = ar liso.");
      }

      var2[0] = this.halo;
      ImGui.setNextItemWidth(180.0F);
      if (ImGui.sliderFloat("Halo da lampada##holofote", var2, 0.0F, 3.0F)) {
         float var6 = var2[0];
         var1.accept(var1x -> {
            if (var1x instanceof HolofoteKeyframe var2x) {
               var2x.halo = var6;
            }
         });
      }
   }

   private static void renderShaderQuality() {
      ImGui.separatorText("Qualidade do shader (todos, salvo neste PC)");
      String[] var0 = new String[Config.PRESETS.length + 1];
      System.arraycopy(Config.PRESETS, 0, var0, 0, Config.PRESETS.length);
      var0[var0.length - 1] = "Personalizado";
      int var1 = Config.currentPreset();
      ImInt var2 = new ImInt(var1 >= 0 ? var1 : var0.length - 1);
      ImGui.setNextItemWidth(180.0F);
      if (ImGui.combo("Preset##holofote", var2, var0) && var2.get() < Config.PRESETS.length) {
         Config.applyPreset(var2.get());
         Config.saveNow();
      }

      if (ImGui.isItemHovered()) {
         ImGui.setTooltip("Rapido pra mexer no editor; Maximo so pra exportar (bem mais lento).");
      }

      float[] var3 = new float[]{Config.cineResolucao * 100.0F};
      ImGui.setNextItemWidth(180.0F);
      if (ImGui.sliderFloat("Resolucao da luz##holofote", var3, 25.0F, 100.0F, "%.0f%%")) {
         Config.cineResolucao = Math.max(0.25F, Math.min(1.0F, var3[0] / 100.0F));
      }

      saveWhenReleased();
      if (ImGui.isItemHovered()) {
         ImGui.setTooltip("Tamanho da imagem da luz em relacao a tela. O que mais pesa.");
      }

      int[] var4 = new int[]{Config.cineAmostras};
      ImGui.setNextItemWidth(180.0F);
      if (ImGui.sliderInt("Amostras (samples)##holofote", var4, 4, 128)) {
         Config.cineAmostras = var4[0];
      }

      saveWhenReleased();
      if (ImGui.isItemHovered()) {
         ImGui.setTooltip("Pontos medidos ao longo de cada feixe. Poucas = granulado (a suavizacao ajuda).");
      }

      var4[0] = Config.cineSombra;
      ImGui.setNextItemWidth(180.0F);
      if (ImGui.sliderInt("Ciclos de sombra##holofote", var4, 0, 256, var4[0] == 0 ? "sem sombra" : "%d blocos")) {
         Config.cineSombra = var4[0];
      }

      saveWhenReleased();
      if (ImGui.isItemHovered()) {
         ImGui.setTooltip("Ate quantos blocos a partir da lampada os blocos fazem sombra no feixe. 0 = luz atravessa tudo.");
      }

      int[] var5 = Config.SOMBRA_RES_OPCOES;
      String[] var6 = new String[var5.length];
      int var7 = 0;

      for (int var8 = 0; var8 < var5.length; var8++) {
         var6[var8] = var5[var8] + " px";
         if (var5[var8] == Config.cineSombraRes) {
            var7 = var8;
         }
      }

      ImInt var10 = new ImInt(var7);
      ImGui.setNextItemWidth(180.0F);
      if (ImGui.combo("Nitidez da sombra##holofote", var10, var6)) {
         Config.cineSombraRes = var5[Math.max(0, Math.min(var5.length - 1, var10.get()))];
         Config.saveNow();
      }

      var4[0] = Config.cineSuavizar;
      ImGui.setNextItemWidth(180.0F);
      if (ImGui.sliderInt("Ciclos de suavizacao##holofote", var4, 0, 4)) {
         Config.cineSuavizar = var4[0];
      }

      saveWhenReleased();
      if (ImGui.isItemHovered()) {
         ImGui.setTooltip("Passadas de desfoque que respeitam as bordas: tiram o granulado.");
      }

      float var9 = CineRenderer.gpuMs;
      if (ShaderMode.packActive() && CineRenderer.recentlyMeasured()) {
         ImGui.text(String.format(Locale.ROOT, "Custo na GPU: %.1f ms por quadro", var9));
      } else {
         ImGui.textDisabled("Custo na GPU: aparece com o shaderpack ligado");
      }
   }

   private static void saveWhenReleased() {
      if (ImGui.isItemDeactivatedAfterEdit()) {
         Config.saveNow();
      }
   }

   public void drawOnTimeline(
      ImDrawList var1, int var2, float var3, float var4, int var5, float var6, float var7, float var8, int var9, TreeMap<Integer, Keyframe> var10
   ) {
      this.acende = HolofoteKeyframeType.isOnAt(var10, var9);
      if (this.acende) {
         Integer var11 = var10.higherKey(var9);
         float var12 = var11 == null ? var8 : var3 + (var11 - var9) / var6;
         float var13 = Math.max(var3, var7);
         float var14 = Math.min(var12, var8);
         if (var14 > var13) {
            int var15 = (int)(Math.min(1.0F, this.r) * 255.0F);
            int var16 = (int)(Math.min(1.0F, this.g) * 255.0F);
            int var17 = (int)(Math.min(1.0F, this.b) * 255.0F);
            int var18 = 1879048192 | var17 << 16 | var16 << 8 | var15;
            float var19 = var2 * 0.45F;
            var1.addRectFilled(var13, var4 - var19, var14, var4 + var19, var18);
         }

         var1.addRectFilled(var3 - var2, var4 - var2, var3 + var2, var4 + var2, var5);
      } else {
         var1.addRectFilled(var3 - var2, var4 - var2, var3 + var2, var4 + var2, var5);
         float var20 = Math.max(1.0F, var2 * 0.45F);
         var1.addRectFilled(var3 - var20, var4 - var20, var3 + var20, var4 + var20, -15066598);
      }
   }

   public JsonObject toJson() {
      JsonObject var1 = new JsonObject();
      var1.addProperty("type", "holofote");
      var1.addProperty("x", this.x);
      var1.addProperty("y", this.y);
      var1.addProperty("z", this.z);
      var1.addProperty("dx", this.dx);
      var1.addProperty("dy", this.dy);
      var1.addProperty("dz", this.dz);
      var1.addProperty("abertura", this.abertura);
      var1.addProperty("alcance", this.alcance);
      var1.addProperty("intensidade", this.intensidade);
      var1.addProperty("r", this.r);
      var1.addProperty("g", this.g);
      var1.addProperty("b", this.b);
      var1.addProperty("piscar", this.piscar);
      var1.addProperty("suavidade", this.suavidade);
      var1.addProperty("densidade", this.densidade);
      var1.addProperty("dispersao", this.dispersao);
      var1.addProperty("poeira", this.poeira);
      var1.addProperty("halo", this.halo);
      return var1;
   }

   public static HolofoteKeyframe fromJson(JsonObject var0) {
      HolofoteKeyframe var1 = new HolofoteKeyframe();
      var1.x = num(var0, "x", 0.0);
      var1.y = num(var0, "y", 0.0);
      var1.z = num(var0, "z", 0.0);
      var1.dx = (float)num(var0, "dx", 0.0);
      var1.dy = (float)num(var0, "dy", -1.0);
      var1.dz = (float)num(var0, "dz", 0.0);
      var1.abertura = (float)num(var0, "abertura", 14.0);
      var1.alcance = (float)num(var0, "alcance", 40.0);
      var1.intensidade = (float)num(var0, "intensidade", 1.0);
      var1.r = (float)num(var0, "r", 1.0);
      var1.g = (float)num(var0, "g", 0.91);
      var1.b = (float)num(var0, "b", 0.75);
      var1.piscar = !var0.has("piscar") || var0.get("piscar").getAsBoolean();
      var1.suavidade = (float)Math.max(0.0, Math.min(1.0, num(var0, "suavidade", 0.35)));
      var1.densidade = (float)Math.max(0.0, Math.min(3.0, num(var0, "densidade", 0.5)));
      var1.dispersao = (float)Math.max(-0.5, Math.min(0.95, num(var0, "dispersao", 0.45F)));
      var1.poeira = (float)Math.max(0.0, Math.min(1.0, num(var0, "poeira", 0.35F)));
      var1.halo = (float)Math.max(0.0, Math.min(5.0, num(var0, "halo", 1.0)));
      return var1;
   }

   private static double num(JsonObject var0, String var1, double var2) {
      try {
         return var0.has(var1) ? var0.get(var1).getAsDouble() : var2;
      } catch (RuntimeException var5) {
         return var2;
      }
   }
}
