package holofote.block;

/**
 * Brilho do bloco ao longo do tempo. Depende so do tempo do jogo e da posicao do bloco (nada de Math.random),
 * entao um replay do Flashback pisca igual em toda exportacao.
 */
public final class LampAnimation {
   /** Acender: {tick desde que ligou, brilho}. Duas falhas, apaga, e pega de vez. */
   private static final float[][] IGNITE = {
      {0.0F, 0.0F}, {1.0F, 0.9F}, {2.0F, 0.0F}, {5.0F, 0.45F}, {6.0F, 0.0F}, {7.0F, 1.0F}, {8.0F, 0.1F},
      {13.0F, 0.7F}, {14.0F, 0.0F}, {15.0F, 0.55F}
   };
   private static final float WARM_START = 15.0F;
   private static final float WARM_END = 34.0F;

   /** Piscada de vez em quando: uma chance por janela. */
   private static final long WINDOW = 140L;
   private static final float CHANCE = 0.6F;
   private static final float[][] BLINKS = {
      {0.1F, 1.0F},
      {0.0F, 0.8F, 0.15F, 1.0F},
      {0.35F, 1.0F, 1.0F, 0.0F, 0.6F},
      {0.55F, 0.4F, 0.65F, 0.05F, 0.9F, 0.2F}
   };

   private LampAnimation() {
   }

   /** @param time tempo do jogo em ticks (com a fracao do tick) */
   public static float brightness(double time, long litAt, long seed, boolean blink) {
      float since = (float)(time - litAt);
      if (since < 0.0F) {
         since = WARM_END;
      }

      if (since < WARM_START) {
         float value = 0.0F;
         for (float[] step : IGNITE) {
            if (since < step[0]) {
               break;
            }
            value = step[1];
         }
         return value;
      }

      if (since < WARM_END) {
         float k = (since - WARM_START) / (WARM_END - WARM_START);
         return 0.55F + 0.45F * k * k * (3.0F - 2.0F * k);
      }

      return blink ? blinkAt(time, seed) : 1.0F;
   }

   private static float blinkAt(double time, long seed) {
      long tick = (long)Math.floor(time);
      long window = Math.floorDiv(tick, WINDOW);
      long h = mix(seed * 0x9E3779B97F4A7C15L + window);
      if ((h & 1023L) >= (long)(CHANCE * 1024.0F)) {
         return 1.0F;
      }

      float[] pattern = BLINKS[(int)((h >>> 10) & 3L)];
      long start = (h >>> 16 & 0xFFFFL) % (WINDOW - pattern.length);
      long step = tick - window * WINDOW - start;
      return step >= 0L && step < pattern.length ? pattern[(int)step] : 1.0F;
   }

   private static long mix(long v) {
      v = (v ^ v >>> 30) * 0xBF58476D1CE4E5B9L;
      v = (v ^ v >>> 27) * 0x94D049BB133111EBL;
      return v ^ v >>> 31;
   }
}
