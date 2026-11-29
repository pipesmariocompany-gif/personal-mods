package holofote.flashback;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.moulberry.flashback.keyframe.interpolation.InterpolationType;
import java.lang.reflect.Type;

public final class HolofoteJson implements JsonSerializer<HolofoteKeyframe>, JsonDeserializer<HolofoteKeyframe> {
   public static JsonObject write(HolofoteKeyframe var0, JsonSerializationContext var1) {
      JsonObject var2 = var0.toJson();
      var2.add("interpolation_type", var1.serialize(var0.interpolationType()));
      return var2;
   }

   public static HolofoteKeyframe read(JsonObject var0, JsonDeserializationContext var1) {
      HolofoteKeyframe var2 = HolofoteKeyframe.fromJson(var0);
      InterpolationType var3 = var0.has("interpolation_type")
         ? (InterpolationType)var1.deserialize(var0.get("interpolation_type"), InterpolationType.class)
         : null;
      var2.interpolationType(var3 == null ? InterpolationType.HOLD : var3);
      return var2;
   }

   public JsonElement serialize(HolofoteKeyframe var1, Type var2, JsonSerializationContext var3) {
      return write(var1, var3);
   }

   public HolofoteKeyframe deserialize(JsonElement var1, Type var2, JsonDeserializationContext var3) throws JsonParseException {
      return read(var1.getAsJsonObject(), var3);
   }
}
