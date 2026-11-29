package holofote.mixin;

import com.moulberry.flashback.keyframe.handler.KeyframeHandler;
import com.moulberry.flashback.keyframe.handler.MinecraftKeyframeHandler;
import com.moulberry.flashback.state.EditorState;
import holofote.Backups;
import holofote.Lights;
import java.nio.file.Path;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {EditorState.class},
   remap = false
)
public abstract class EditorStateMixin {
   @Inject(
      method = {"applyKeyframes(Lcom/moulberry/flashback/keyframe/handler/KeyframeHandler;FJ)V"},
      at = {@At("HEAD")},
      remap = false
   )
   private void holofote$beginFrame(KeyframeHandler var1, float var2, long var3, CallbackInfo var5) {
      if (var1 instanceof MinecraftKeyframeHandler) {
         Lights.beginFrame();
      }
   }

   @Inject(
      method = {"save(Ljava/nio/file/Path;)V"},
      at = {@At("TAIL")},
      remap = false
   )
   private void holofote$backup(Path var1, CallbackInfo var2) {
      Backups.afterSave(var1);
   }
}
