package holofote.flashback;

import com.moulberry.flashback.keyframe.change.KeyframeChange;
import com.moulberry.flashback.keyframe.handler.KeyframeHandler;
import holofote.BeamRenderer;
import holofote.HolofoteClient;
import holofote.Lights;

public final class HolofoteChange implements KeyframeChange {
   private final HolofoteKeyframe source;
   private final float mult;
   private static boolean loggedFirst;

   public HolofoteChange(HolofoteKeyframe var1, float var2) {
      this.source = var1;
      this.mult = var2;
   }

   public void apply(KeyframeHandler var1) {
      HolofoteKeyframe var2 = this.source;
      if (!loggedFirst) {
         loggedFirst = true;
         HolofoteClient.LOG
            .info(
               "[holofote] primeiro holofote de trilha aceso: raiz {} {} {}",
               new Object[]{(int)Math.floor(var2.x), (int)Math.floor(var2.y), (int)Math.floor(var2.z)}
            );
         BeamRenderer.requestDiag();
      }

      float var3 = var2.intensidade * this.mult;
      Lights.putFrame(
         var2,
         new Lights.Light(
            var2.x,
            var2.y,
            var2.z,
            var2.dx,
            var2.dy,
            var2.dz,
            var2.abertura,
            var2.alcance,
            var2.r,
            var2.g,
            var2.b,
            var3,
            var2.suavidade,
            var2.densidade,
            var2.dispersao,
            var2.poeira,
            var2.halo,
            Lights.AUTO
         )
      );
   }

   public KeyframeChange interpolate(KeyframeChange var1, double var2) {
      return this;
   }
}
