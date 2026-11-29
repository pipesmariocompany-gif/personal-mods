package holofote;

import com.moulberry.flashback.Flashback;
import holofote.client.BlockLamps;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class Lights {
   public static final float DENSIDADE = 0.5F;
   public static final float DISPERSAO = 0.45F;
   public static final float POEIRA = 0.35F;
   public static final float HALO = 1.0F;
   public static final int MAX = 8;
   /** Estilo automatico (teste e Flashback): PSX sem shaderpack, Cinema com shaderpack. Os blocos escolhem o seu. */
   public static final int AUTO = -1;
   private static volatile Lights.Light test;
   private static final Map<Object, Lights.Light> FRAME = new IdentityHashMap<>();

   private Lights() {
   }

   public static void setTest(Lights.Light var0) {
      test = var0;
   }

   public static synchronized void beginFrame() {
      FRAME.clear();
   }

   public static synchronized void putFrame(Object var0, Lights.Light var1) {
      FRAME.put(var0, var1);
   }

   public static synchronized List<Lights.Light> current(Vec3 camera) {
      ArrayList<Lights.Light> var0 = new ArrayList<>(8);
      Lights.Light var1 = test;
      if (var1 != null && var1.intensity() > 0.0F) {
         var0.add(var1);
      }

      boolean var2;
      try {
         var2 = Flashback.isInReplay();
      } catch (Throwable var5) {
         var2 = false;
      }

      if (var2) {
         for (Lights.Light var4 : FRAME.values()) {
            if (var0.size() >= 8) {
               break;
            }

            if (var4.intensity() > 0.0F) {
               var0.add(var4);
            }
         }
      } else if (!FRAME.isEmpty()) {
         FRAME.clear();
      }

      var0.addAll(BlockLamps.nearest(camera, MAX - var0.size()));
      return var0;
   }

   public record Light(
      double x,
      double y,
      double z,
      float dx,
      float dy,
      float dz,
      float halfAngleDeg,
      float range,
      float r,
      float g,
      float b,
      float intensity,
      float softness,
      float density,
      float anisotropy,
      float dust,
      float halo,
      int style
   ) {
      /** A mesma luz apagada: usada pra um estilo pular as luzes do outro sem mudar a ordem (a ordem e a das sombras). */
      public Light dark() {
         return new Light(x, y, z, dx, dy, dz, halfAngleDeg, range, r, g, b, 0.0F, softness, density, anisotropy, dust, 0.0F, style);
      }
   }
}
