package holofote.mixin;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.Keyframe.TypeAdapter;
import holofote.flashback.HolofoteJson;
import holofote.flashback.HolofoteKeyframe;
import java.lang.reflect.Type;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {TypeAdapter.class},
   remap = false
)
public abstract class KeyframeTypeAdapterMixin {
   @Inject(
      method = {"deserialize(Lcom/google/gson/JsonElement;Ljava/lang/reflect/Type;Lcom/google/gson/JsonDeserializationContext;)Lcom/moulberry/flashback/keyframe/Keyframe;"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void holofote$read(JsonElement var1, Type var2, JsonDeserializationContext var3, CallbackInfoReturnable<Keyframe> var4) {
      if (var1 != null && var1.isJsonObject()) {
         JsonObject var5 = var1.getAsJsonObject();
         if (var5.has("type") && "holofote".equals(var5.get("type").getAsString())) {
            var4.setReturnValue(HolofoteJson.read(var5, var3));
         }
      }
   }

   @Inject(
      method = {"serialize(Lcom/moulberry/flashback/keyframe/Keyframe;Ljava/lang/reflect/Type;Lcom/google/gson/JsonSerializationContext;)Lcom/google/gson/JsonElement;"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void holofote$write(Keyframe var1, Type var2, JsonSerializationContext var3, CallbackInfoReturnable<JsonElement> var4) {
      if (var1 instanceof HolofoteKeyframe var5) {
         var4.setReturnValue(HolofoteJson.write(var5, var3));
      }
   }
}
