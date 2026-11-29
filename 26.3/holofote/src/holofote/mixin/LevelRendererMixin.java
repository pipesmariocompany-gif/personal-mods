package holofote.mixin;

import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import holofote.HolofoteClient;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = {LevelRenderer.class}, remap = false)
public abstract class LevelRendererMixin {
   private static boolean holofote$logged;

   @Inject(
      method = {"render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Lorg/joml/Vector4f;ZZ)V"},
      at = {@At("RETURN")},
      remap = false,
      require = 1
   )
   private void holofote$afterLevel(
      GraphicsResourceAllocator allocator,
      boolean flag,
      CameraRenderState camera,
      GpuBufferSlice fog,
      Vector4f fogColor,
      boolean renderSky,
      boolean renderOutline,
      CallbackInfo info
   ) {
      if (!holofote$logged) {
         holofote$logged = true;
         HolofoteClient.LOG.info("[holofote] gancho do holofote shader ativo (fim do LevelRenderer.render)");
      }

      try {
         HolofoteClient.renderShader(camera);
      } catch (Throwable error) {
         HolofoteClient.LOG.error("[holofote] erro no holofote shader", error);
      }
   }
}