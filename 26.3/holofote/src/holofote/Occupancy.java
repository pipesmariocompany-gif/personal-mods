package holofote;

import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

final class Occupancy {
   static final int SIZE = 128;
   static final int SLOTS = 8;
   private static final long REFRESH_TICKS = 40L;
   static final Occupancy.Slot[] SLOTS_STATE = new Occupancy.Slot[8];
   private static boolean loggedFirst;

   private Occupancy() {
   }

   static void update(List<Lights.Light> var0, ClientLevel var1) {
      if (var1 == null) {
         for (Occupancy.Slot var15 : SLOTS_STATE) {
            var15.valid = false;
         }
      } else {
         long var2 = var1.getGameTime();
         boolean var4 = false;

         for (int var5 = 0; var5 < 8; var5++) {
            Occupancy.Slot var6 = SLOTS_STATE[var5];
            if (var5 >= var0.size()) {
               var6.valid = false;
               var6.key = null;
            } else {
               Lights.Light var7 = (Lights.Light)var0.get(var5);
               String var8 = keyOf(var7);
               boolean var9 = !var8.equals(var6.key);
               boolean var10 = var6.valid && var2 != var6.builtAt && Math.abs(var2 - var6.builtAt) >= 40L;
               if ((var9 || var10) && !var4) {
                  var4 = true;
                  long var11 = System.nanoTime();
                  build(var6, var7, var1);
                  var6.key = var8;
                  var6.builtAt = var2;
                  if (!loggedFirst) {
                     loggedFirst = true;
                     HolofoteClient.LOG
                        .info(
                           "[holofote] sombra: grade de blocos {}x{}x{} montada em {} ms",
                           new Object[]{var6.nx, var6.ny, var6.nz, String.format("%.1f", (System.nanoTime() - var11) / 1000000.0)}
                        );
                  }
               } else if (var9) {
                  var6.valid = false;
               }
            }
         }
      }
   }

   private static String keyOf(Lights.Light var0) {
      return (int)Math.floor(var0.x())
         + ","
         + (int)Math.floor(var0.y())
         + ","
         + (int)Math.floor(var0.z())
         + ","
         + Math.round(var0.dx() * 100.0F)
         + ","
         + Math.round(var0.dy() * 100.0F)
         + ","
         + Math.round(var0.dz() * 100.0F)
         + ","
         + Math.round(var0.range())
         + ","
         + Math.round(var0.halfAngleDeg());
   }

   private static void build(Occupancy.Slot var0, Lights.Light var1, ClientLevel var2) {
      double var3 = var1.x();
      double var5 = var1.y();
      double var7 = var1.z();
      double var9 = var1.range();
      double var11 = Math.toRadians(Math.min(80.0F, var1.halfAngleDeg()));
      double var13 = var3 + var1.dx() * var9;
      double var15 = var5 + var1.dy() * var9;
      double var17 = var7 + var1.dz() * var9;
      double var19 = Math.min(var9, var9 * Math.tan(var11));
      int[] var21 = new int[3];
      int[] var22 = new int[3];
      double[] var23 = new double[]{var3, var5, var7};
      double[] var24 = new double[]{var13, var15, var17};
      double[] var25 = new double[]{var1.dx(), var1.dy(), var1.dz()};

      for (int var26 = 0; var26 < 3; var26++) {
         double var27 = var19 * Math.sqrt(Math.max(0.0, 1.0 - var25[var26] * var25[var26]));
         int var29 = (int)Math.floor(Math.min(var23[var26], var24[var26] - var27)) - 2;
         int var30 = (int)Math.ceil(Math.max(var23[var26], var24[var26] + var27)) + 2;
         if (var30 - var29 > 128) {
            int var31 = (int)Math.floor(var23[var26]) - 64;
            var29 = Math.max(var29, Math.min(var31, var30 - 128));
            var30 = var29 + 128;
         }

         var21[var26] = var29;
         var22[var26] = Math.max(1, var30 - var29);
      }

      byte[] var42 = new byte[var22[0] * var22[1] * var22[2]];
      byte var43 = 0;
      int var28 = var2.getSectionsCount();

      for (int var44 = 0; var44 < var22[2]; var44++) {
         int var45 = var21[2] + var44;

         for (int var46 = 0; var46 < var22[0]; var46++) {
            int var32 = var21[0] + var46;
            if (var2.hasChunk(var32 >> 4, var45 >> 4)) {
               LevelChunk var33 = var2.getChunk(var32 >> 4, var45 >> 4);
               int var34 = 0;

               while (var34 < var22[1]) {
                  int var35 = var21[1] + var34;
                  int var36 = var2.getSectionIndex(var35);
                  if (var36 >= var43 && var36 < var28) {
                     LevelChunkSection var37 = var33.getSection(var36);
                     int var38 = (var35 >> 4 << 4) + 16;
                     if (var37 != null && !var37.hasOnlyAir()) {
                        for (int var39 = Math.min(var22[1], var34 + (var38 - var35)); var34 < var39; var34++) {
                           int var40 = var21[1] + var34;
                           BlockState var41 = var37.getBlockState(var32 & 15, var40 & 15, var45 & 15);
                           if (var41.canOcclude()) {
                              var42[var46 + var22[0] * (var34 + var22[1] * var44)] = -1;
                           }
                        }
                     } else {
                        var34 += var38 - var35;
                     }
                  } else {
                     var34++;
                  }
               }
            }
         }
      }

      var0.ox = var21[0];
      var0.oy = var21[1];
      var0.oz = var21[2];
      var0.nx = var22[0];
      var0.ny = var22[1];
      var0.nz = var22[2];
      var0.pending = var42;
      var0.valid = true;
   }

   static {
      for (int var0 = 0; var0 < 8; var0++) {
         SLOTS_STATE[var0] = new Occupancy.Slot();
      }
   }

   static final class Slot {
      String key;
      long builtAt = Long.MIN_VALUE;
      int ox;
      int oy;
      int oz;
      int nx;
      int ny;
      int nz;
      boolean valid;
      byte[] pending;
   }
}
