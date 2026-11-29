package holofote;

import com.mojang.blaze3d.platform.InputConstants;
import com.moulberry.flashback.keyframe.KeyframeRegistry;
import holofote.block.HolofoteBlock;
import holofote.block.HolofoteBlockEntity;
import holofote.client.BlockLamps;
import holofote.client.HolofoteBlockRenderer;
import holofote.client.LampScreen;
import holofote.flashback.HolofoteKeyframeType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import org.joml.Vector3fc;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HolofoteClient implements ClientModInitializer {
   public static final Logger LOG = LoggerFactory.getLogger("holofote");
   private static KeyMapping testKey;

   @Override
   public void onInitializeClient() {
      Config.load();
      if (FabricLoader.getInstance().isModLoaded("flashback")) {
         Flashback.register();
      }

      BlockLamps.init();
      BlockEntityRendererRegistry.register(HolofoteMod.BLOCK_ENTITY, context -> new HolofoteBlockRenderer());
      HolofoteBlock.screenOpener = HolofoteClient::openScreen;
      testKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.holofote.teste", InputConstants.KEY_F8, KeyMapping.Category.MISC));
      ClientTickEvents.END_CLIENT_TICK.register(HolofoteClient::tick);
      if (Config.depoisTranslucidos) {
         LevelRenderEvents.AFTER_TRANSLUCENT_FEATURES.register(HolofoteClient::render);
      } else {
         LevelRenderEvents.AFTER_SOLID_FEATURES.register(HolofoteClient::render);
      }

      LOG.info("[holofote] pronto: bloco holofote:holofote (botao direito configura), F8 = holofote de teste, Shift+F8 = apaga");
   }

   /** Separado pra nao carregar classes do Flashback quando ele nao esta instalado. */
   private static final class Flashback {
      static void register() {
         KeyframeRegistry.register(HolofoteKeyframeType.INSTANCE);
      }
   }

   private static void openScreen(BlockPos pos) {
      Minecraft client = Minecraft.getInstance();
      if (client.level != null && client.level.getBlockEntity(pos) instanceof HolofoteBlockEntity lamp) {
         client.gui.setScreen(new LampScreen(pos, lamp.settings()));
      }
   }

   private static void render(LevelRenderContext context) {
      ShaderMode.tickFrame();
      if (ShaderMode.vanillaOn()) {
         BeamRenderer.render(context.levelState().cameraRenderState, false);
      }
   }

   public static void renderShader(CameraRenderState camera) {
      ShaderMode.tickFrame();
      if (ShaderMode.shaderOn()) {
         BeamRenderer.render(camera, true);
      }
   }

   private static void tick(Minecraft client) {
      while (testKey.consumeClick()) {
         if (client.level == null) {
            continue;
         }

         Config.load();
         if (InputConstants.isKeyDown(InputConstants.KEY_LSHIFT)) {
            Lights.setTest(null);
            LOG.info("[holofote] holofote de teste apagado");
         } else {
            placeTest(client);
            BeamRenderer.requestDiag();
         }
      }
   }

   private static void placeTest(Minecraft client) {
      Camera camera = client.gameRenderer.mainCamera();
      BlockPos at = camera.blockPosition();
      Vector3fc forward = camera.forwardVector();
      float length = (float)Math.sqrt(forward.x() * forward.x() + forward.y() * forward.y() + forward.z() * forward.z());
      if (length >= 1.0E-4F) {
         float[] color = Config.cor;
         Lights.setTest(
            new Lights.Light(
               at.getX() + 0.5,
               at.getY() + 0.5,
               at.getZ() + 0.5,
               forward.x() / length,
               forward.y() / length,
               forward.z() / length,
               Config.abertura,
               Config.alcance,
               color[0],
               color[1],
               color[2],
               Config.intensidade,
               Config.suavidade,
               Lights.DENSIDADE,
               Lights.DISPERSAO,
               Lights.POEIRA,
               Lights.HALO,
               Lights.AUTO
            )
         );
      }
   }
}
