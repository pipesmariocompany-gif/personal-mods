package holofote.flashback;

public final class Flicker {
   private static final float[][] PATTERN = new float[][]{
      {0.0F, 1.0F}, {1.0F, 0.0F}, {2.0F, 0.8F}, {2.5F, 0.0F}, {4.0F, 1.0F}, {4.7F, 0.0F}, {5.2F, 0.55F}, {6.5F, 0.0F}, {7.0F, 1.0F}
   };

   private Flicker() {
   }

   public static float at(float var0) {
      float var1 = 1.0F;

      for (float[] var5 : PATTERN) {
         if (!(var0 >= var5[0])) {
            break;
         }

         var1 = var5[1];
      }

      return var1;
   }
}
