package holofote.client;

import holofote.block.HolofoteBlockEntity;
import holofote.block.LampPayload;
import holofote.block.LampSettings;
import java.util.Locale;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.Mth;

/**
 * Configuracao de um bloco holofote (botao direito no bloco). Os controles ficam nas laterais e o meio da tela
 * fica livre: cada mudanca vai pro bloco na hora, entao da pra ver a luz enquanto mexe.
 */
public class LampScreen extends Screen {
   private static final int WIDTH = 140;
   private static final int ROW = 22;

   private final BlockPos pos;
   private boolean on;
   private int style;
   private float yaw;
   private float pitch;
   private float angle;
   private float range;
   private float intensity;
   private float r;
   private float g;
   private float b;
   private float softness;
   private float density;
   private float scatter;
   private float dust;
   private float halo;
   private boolean blink;
   private boolean dirty;

   public LampScreen(BlockPos pos, LampSettings s) {
      super(Component.translatable("screen.holofote.titulo"));
      this.pos = pos;
      on = s.on();
      style = s.style();
      yaw = s.yaw();
      pitch = s.pitch();
      angle = s.angle();
      range = s.range();
      intensity = s.intensity();
      r = s.r();
      g = s.g();
      b = s.b();
      softness = s.softness();
      density = s.density();
      scatter = s.scatter();
      dust = s.dust();
      halo = s.halo();
      blink = s.blink();
   }

   private LampSettings settings() {
      return new LampSettings(on, style, yaw, pitch, angle, range, intensity, r, g, b, softness, density, scatter, dust, halo, blink);
   }

   @Override
   protected void init() {
      int left = 6;
      int right = width - WIDTH - 6;
      int top = Math.max(18, (height - 9 * ROW) / 2);

      addRenderableWidget(CycleButton.onOffBuilder(on).create(left, top, WIDTH, 20, Component.literal("Luz"), (button, value) -> {
         on = value;
         dirty = true;
      }));
      addRenderableWidget(CycleButton.<Integer>builder(v -> Component.literal(v == LampSettings.PSX ? "PSX" : "Cinema"), style)
         .withValues(LampSettings.CINEMA, LampSettings.PSX)
         .create(left, top + ROW, WIDTH, 20, Component.literal("Estilo"), (button, value) -> {
            style = value;
            dirty = true;
         }));
      slider(left, top + 2 * ROW, "Giro", -180.0F, 180.0F, yaw, "%.0f°", v -> yaw = v);
      slider(left, top + 3 * ROW, "Inclinação", -90.0F, 90.0F, pitch, "%.0f°", v -> pitch = v);
      addRenderableWidget(Button.builder(Component.literal("Virar pro meu olhar"), button -> aimWithView())
         .bounds(left, top + 4 * ROW, WIDTH, 20)
         .build());
      slider(left, top + 5 * ROW, "Abertura", 2.0F, 60.0F, angle, "%.0f°", v -> angle = v);
      slider(left, top + 6 * ROW, "Alcance", 4.0F, 96.0F, range, "%.0f blocos", v -> range = v);
      slider(left, top + 7 * ROW, "Borda suave", 0.0F, 1.0F, softness, "%.2f", v -> softness = v);
      addRenderableWidget(CycleButton.onOffBuilder(blink)
         .create(left, top + 8 * ROW, WIDTH, 20, Component.literal("Piscar às vezes"), (button, value) -> {
            blink = value;
            dirty = true;
         }));

      slider(right, top, "Intensidade", 0.0F, 4.0F, intensity, "%.2f", v -> intensity = v);
      slider(right, top + ROW, "Vermelho", 0.0F, 255.0F, r * 255.0F, "%.0f", v -> r = v / 255.0F);
      slider(right, top + 2 * ROW, "Verde", 0.0F, 255.0F, g * 255.0F, "%.0f", v -> g = v / 255.0F);
      slider(right, top + 3 * ROW, "Azul", 0.0F, 255.0F, b * 255.0F, "%.0f", v -> b = v / 255.0F);
      slider(right, top + 4 * ROW, "Volume", 0.0F, 2.0F, density, "%.2f", v -> density = v);
      slider(right, top + 5 * ROW, "Poeira", 0.0F, 1.0F, dust, "%.2f", v -> dust = v);
      slider(right, top + 6 * ROW, "Contraluz", 0.0F, 0.9F, scatter, "%.2f", v -> scatter = v);
      slider(right, top + 7 * ROW, "Brilho da lente", 0.0F, 3.0F, halo, "%.2f", v -> halo = v);
      addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
         .bounds(right, top + 8 * ROW, WIDTH, 20)
         .build());
   }

   /**
    * Vira o feixe pro mesmo lado que o jogador esta olhando. (Com a tela aberta pelo botao direito a mira esta
    * no proprio bloco, entao o que vale e a direcao do olhar.)
    */
   private void aimWithView() {
      Player player = minecraft.player;
      if (player == null) {
         return;
      }

      yaw = Mth.wrapDegrees(player.getYRot());
      pitch = player.getXRot();
      dirty = true;
      rebuildWidgets();
   }

   private void slider(int x, int y, String name, float min, float max, float current, String format, Consumer<Float> setter) {
      addRenderableWidget(new Slider(x, y, name, min, max, current, format, value -> {
         setter.accept(value);
         dirty = true;
      }));
   }

   @Override
   public void tick() {
      if (minecraft.level == null || !(minecraft.level.getBlockEntity(pos) instanceof HolofoteBlockEntity)) {
         dirty = false;
         onClose();
         return;
      }
      send();
   }

   private void send() {
      if (dirty && ClientPlayNetworking.canSend(LampPayload.TYPE)) {
         dirty = false;
         ClientPlayNetworking.send(new LampPayload(pos, settings()));
      }
   }

   @Override
   public void removed() {
      if (minecraft.getConnection() != null) {
         send();
      }
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   /** Sem escurecer nem borrar o mundo: a luz precisa aparecer enquanto se ajusta. */
   @Override
   public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      int top = Math.max(18, (height - 9 * ROW) / 2);
      int right = width - WIDTH - 6;
      graphics.fill(2, top - 16, WIDTH + 10, top + 9 * ROW + 2, 0x90000000);
      graphics.fill(right - 4, top - 16, width - 2, top + 9 * ROW + 2, 0x90000000);
      graphics.centeredText(font, title, 6 + WIDTH / 2, top - 12, 0xFFFFFFFF);
      int color = 0xFF000000 | (int)(r * 255.0F) << 16 | (int)(g * 255.0F) << 8 | (int)(b * 255.0F);
      graphics.fill(right, top - 13, right + WIDTH, top - 4, color);
      super.extractRenderState(graphics, mouseX, mouseY, partialTick);
   }

   private static final class Slider extends AbstractSliderButton {
      private final String name;
      private final float min;
      private final float max;
      private final String format;
      private final Consumer<Float> setter;

      Slider(int x, int y, String name, float min, float max, float current, String format, Consumer<Float> setter) {
         super(x, y, WIDTH, 20, Component.empty(), Math.max(0.0, Math.min(1.0, (current - min) / (max - min))));
         this.name = name;
         this.min = min;
         this.max = max;
         this.format = format;
         this.setter = setter;
         updateMessage();
      }

      private float current() {
         return min + (float)value * (max - min);
      }

      @Override
      protected void updateMessage() {
         setMessage(Component.literal(name + ": " + String.format(Locale.ROOT, format, current())));
      }

      @Override
      protected void applyValue() {
         setter.accept(current());
      }
   }
}
