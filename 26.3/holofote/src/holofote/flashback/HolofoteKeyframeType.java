package holofote.flashback;

import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.KeyframeType;
import com.moulberry.flashback.keyframe.KeyframeType.KeyframeCreatePopup;
import com.moulberry.flashback.keyframe.change.KeyframeChange;
import com.moulberry.flashback.keyframe.handler.KeyframeHandler;
import com.moulberry.flashback.keyframe.handler.MinecraftKeyframeHandler;
import holofote.Config;
import java.util.TreeMap;
import java.util.Map.Entry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import org.joml.Vector3fc;

public final class HolofoteKeyframeType implements KeyframeType<HolofoteKeyframe> {
   public static final HolofoteKeyframeType INSTANCE = new HolofoteKeyframeType();
   public static final String ID = "HOLOFOTE";

   private HolofoteKeyframeType() {
   }

   public String icon() {
      return null;
   }

   public String name() {
      return "Holofote";
   }

   public String id() {
      return "HOLOFOTE";
   }

   public Class<? extends KeyframeChange> keyframeChangeType() {
      return HolofoteChange.class;
   }

   public boolean supportsHandler(KeyframeHandler var1) {
      return var1 instanceof MinecraftKeyframeHandler;
   }

   public boolean allowChangingInterpolationType() {
      return false;
   }

   public boolean allowApplyingDuplicateKeyframeChanges() {
      return true;
   }

   public boolean neverApplyLastKeyframe() {
      return true;
   }

   public boolean cullKeyframesInTimelineToTheLeft() {
      return false;
   }

   public boolean hasCustomKeyframeChangeCalculation() {
      return true;
   }

   public KeyframeChange customKeyframeChange(TreeMap<Integer, Keyframe> var1, float var2) {
      Entry var3 = var1.floorEntry((int)Math.floor(var2));
      if (!(var3 != null && var3.getValue() instanceof HolofoteKeyframe var4)) {
         return null;
      } else if (!isOnAt(var1, (Integer)var3.getKey())) {
         return null;
      } else {
         float var7 = Math.max(0.0F, var2 - ((Integer)var3.getKey()).intValue());
         float var6 = var4.piscar ? Flicker.at(var7) : 1.0F;
         return new HolofoteChange(var4, var6);
      }
   }

   public static boolean isOnAt(TreeMap<Integer, Keyframe> var0, int var1) {
      return var0.headMap(var1, true).size() % 2 == 1;
   }

   public HolofoteKeyframe createDirect() {
      Camera var1 = Minecraft.getInstance().gameRenderer.mainCamera();
      HolofoteKeyframe var2 = new HolofoteKeyframe();
      aimFromCamera(var2, var1);
      var2.abertura = Config.abertura;
      var2.alcance = Config.alcance;
      var2.intensidade = Config.intensidade;
      var2.r = Config.cor[0];
      var2.g = Config.cor[1];
      var2.b = Config.cor[2];
      var2.piscar = true;
      var2.suavidade = Config.suavidade;
      return var2;
   }

   static void aimFromCamera(HolofoteKeyframe var0, Camera var1) {
      BlockPos var2 = var1.blockPosition();
      Vector3fc var3 = var1.forwardVector();
      float var4 = (float)Math.sqrt(var3.x() * var3.x() + var3.y() * var3.y() + var3.z() * var3.z());
      var0.x = var2.getX() + 0.5;
      var0.y = var2.getY() + 0.5;
      var0.z = var2.getZ() + 0.5;
      if (var4 > 1.0E-4F) {
         var0.dx = var3.x() / var4;
         var0.dy = var3.y() / var4;
         var0.dz = var3.z() / var4;
      }
   }

   public KeyframeCreatePopup<HolofoteKeyframe> createPopup() {
      return this::createDirect;
   }
}
