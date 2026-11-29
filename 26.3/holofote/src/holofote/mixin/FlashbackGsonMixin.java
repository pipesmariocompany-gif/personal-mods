package holofote.mixin;

import com.google.gson.GsonBuilder;
import com.moulberry.flashback.FlashbackGson;
import holofote.flashback.HolofoteJson;
import holofote.flashback.HolofoteKeyframe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {FlashbackGson.class},
   remap = false
)
public abstract class FlashbackGsonMixin {
   @Inject(
      method = {"build()Lcom/google/gson/GsonBuilder;"},
      at = {@At("RETURN")},
      remap = false
   )
   private static void holofote$adapter(CallbackInfoReturnable<GsonBuilder> var0) {
      ((GsonBuilder)var0.getReturnValue()).registerTypeAdapter(HolofoteKeyframe.class, new HolofoteJson());
   }
}
