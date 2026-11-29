package holofote.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import holofote.HolofoteMod;
import holofote.block.HolofoteBlockEntity;
import holofote.block.LampSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Pontos no meio de cada face, desenhados so enquanto o jogador segura o item Holofote: cinza com o bloco apagado,
 * e aceso com o mesmo brilho (animacao de acender e piscadas) do feixe. Sem o item o bloco e invisivel.
 */
public class HolofoteBlockRenderer implements BlockEntityRenderer<HolofoteBlockEntity, HolofoteBlockRenderer.State> {
   private static final float PIXEL = 1.0F / 16.0F;
   private static final Identifier WHITE = HolofoteMod.id("textures/block/branco.png");

   private static boolean holdingItem() {
      Player player = Minecraft.getInstance().player;
      // so a mao principal: e a mesma regra da mira (CollisionContext.isHoldingItem)
      return player != null && player.getMainHandItem().is(HolofoteMod.ITEM);
   }

   public static class State extends BlockEntityRenderState {
      boolean shown;
      float brightness;
      float r;
      float g;
      float b;
   }

   @Override
   public State createRenderState() {
      return new State();
   }

   @Override
   public void extractRenderState(
      HolofoteBlockEntity lamp, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking
   ) {
      BlockEntityRenderer.super.extractRenderState(lamp, state, partialTick, camera, breaking);
      state.shown = holdingItem();
      LampSettings settings = lamp.settings();
      state.brightness = lamp.getLevel() instanceof ClientLevel level
         ? BlockLamps.brightness(lamp, level.getGameTime() + (double)partialTick)
         : 0.0F;
      state.r = settings.r();
      state.g = settings.g();
      state.b = settings.b();
   }

   @Override
   public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
      if (!state.shown) {
         return;
      }

      float k = Math.max(0.0F, Math.min(1.0F, state.brightness));
      // ponto apagado: cinza claro, pra dar pra achar um bloco desligado
      int off = argb(1.0F, 0.45F, 0.44F, 0.42F);

      // miolo quase branco (2x2 pixels) e uma borda da cor da luz (4x4 pixels, meio transparente)
      int core = argb(k, mix(state.r), mix(state.g), mix(state.b));
      int edge = argb(0.35F * k, state.r, state.g, state.b);
      // tipo "olhos": brilho proprio no jogo puro e nos shaderpacks (que tratam os olhos de aranha como luz)
      collector.submitCustomGeometry(poses, RenderTypes.eyes(WHITE), (pose, buffer) -> {
         for (int axis = 0; axis < 3; axis++) {
            for (int side = 0; side < 2; side++) {
               // dos dois lados: o bloco e invisivel, entao os pontos de tras tambem aparecem atraves dele
               for (boolean inside : new boolean[]{false, true}) {
                  square(pose, buffer, axis, side, inside, PIXEL, 0.001F, off);
                  if (k > 0.01F) {
                     square(pose, buffer, axis, side, inside, 2.0F * PIXEL, 0.002F, edge);
                     square(pose, buffer, axis, side, inside, PIXEL, 0.004F, core);
                  }
               }
            }
         }
      });
   }

   private static void square(
      PoseStack.Pose pose, VertexConsumer buffer, int axis, int side, boolean inside, float half, float lift, int color
   ) {
      // cada lado sai um pouco do plano na direcao de quem ve: miolo por cima da borda, borda por cima do ponto apagado
      float out = inside ? -lift : lift;
      float depth = side == 0 ? -out : 1.0F + out;
      // ordem dos cantos vista de fora (invertida nas faces do lado negativo)
      float[][] corners = {{-1.0F, -1.0F}, {1.0F, -1.0F}, {1.0F, 1.0F}, {-1.0F, 1.0F}};
      for (int i = 0; i < 4; i++) {
         float[] c = corners[(side == 1) != inside ? i : 3 - i];
         float[] p = new float[3];
         p[axis] = depth;
         p[(axis + 1) % 3] = 0.5F + c[0] * half;
         p[(axis + 2) % 3] = 0.5F + c[1] * half;
         float[] normal = new float[3];
         normal[axis] = (side == 0) != inside ? -1.0F : 1.0F;
         buffer.addVertex(pose, p[0], p[1], p[2])
            .setColor(color)
            .setUv(c[0] * 0.5F + 0.5F, c[1] * 0.5F + 0.5F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(0xF000F0)
            .setNormal(pose, normal[0], normal[1], normal[2]);
      }
   }

   private static float mix(float channel) {
      return channel + (1.0F - channel) * 0.65F;
   }

   private static int argb(float a, float r, float g, float b) {
      return (int)(a * 255.0F) << 24 | (int)(r * 255.0F) << 16 | (int)(g * 255.0F) << 8 | (int)(b * 255.0F);
   }
}
