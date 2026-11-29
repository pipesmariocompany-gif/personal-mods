package holofote;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Predicate;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

final class Highlights {
   static final int MAX = 48;
   private static final double ENTITY_RANGE = 96.0;
   private static final int CHUNK_RADIUS = 4;
   private static final int SECTION_RADIUS = 4;
   private static final long RESCAN_TICKS = 40L;
   private static final String LIVROS = "livrosjogos";
   static final float[] MIN = new float[144];
   static final float[] MAX_ = new float[144];
   static int count;
   private static final List<double[]> blockBoxes = new ArrayList<>();
   private static ClientLevel scanLevel;
   private static long scanAt = Long.MIN_VALUE;
   private static int scanCx = Integer.MIN_VALUE;
   private static int scanCy;
   private static int scanCz;
   private static boolean loggedFirst;
   private static boolean loggedError;
   private static final Map<Block, Boolean> IS_LIVRO = new IdentityHashMap<>();
   private static final Predicate<BlockState> LIVRO_STATE = var0 -> isLivro(var0.getBlock());
   private static final double[] cand = new double[1792];
   private static int candN;

   private Highlights() {
   }

   static void update(Vec3 var0) {
      count = 0;
      candN = 0;
      Minecraft var1 = Minecraft.getInstance();
      ClientLevel var2 = var1.level;
      if (var2 != null && var0 != null && Config.recorte) {
         try {
            entities(var1, var2, var0);
            blocks(var2, var0);
            pick(var0);
         } catch (Throwable var4) {
            count = 0;
            if (!loggedError) {
               loggedError = true;
               HolofoteClient.LOG.warn("[holofote] recorte de entidades/livros falhou (luz continua sem recorte): {}", var4.toString(), var4);
            }
         }
      }
   }

   private static void entities(Minecraft var0, ClientLevel var1, Vec3 var2) {
      float var3 = var0.getDeltaTracker().getGameTimeDeltaPartialTick(false);
      Entity var4 = var0.getCameraEntity();
      boolean var5 = var0.options.getCameraType().isFirstPerson();
      double var6 = 9216.0;

      for (Entity var9 : var1.entitiesForRendering()) {
         if (var9 instanceof LivingEntity && !var9.isSpectator() && !var9.isInvisible() && (var9 != var4 || !var5)) {
            Vec3 var10 = var9.getPosition(var3);
            if (!(var10.distanceToSqr(var2) > var6)) {
               Vec3 var11 = var9.position();
               AABB var12 = var9.getBoundingBox();
               double var13 = var10.x - var11.x;
               double var15 = var10.y - var11.y;
               double var17 = var10.z - var11.z;
               add(
                  var2,
                  var12.minX + var13 - 0.2,
                  var12.minY + var15 + 0.03,
                  var12.minZ + var17 - 0.2,
                  var12.maxX + var13 + 0.2,
                  var12.maxY + var15 + 0.15,
                  var12.maxZ + var17 + 0.2
               );
            }
         }
      }
   }

   private static void blocks(ClientLevel var0, Vec3 var1) {
      if (FabricLoader.getInstance().isModLoaded("livrosjogos")) {
         int var2 = (int)Math.floor(var1.x) >> 4;
         int var3 = (int)Math.floor(var1.y) >> 4;
         int var4 = (int)Math.floor(var1.z) >> 4;
         long var5 = var0.getGameTime();
         boolean var7 = var2 != scanCx || var4 != scanCz || Math.abs(var3 - scanCy) > 1;
         if (var0 != scanLevel || var7 || Math.abs(var5 - scanAt) >= 40L) {
            long var8 = System.nanoTime();
            scan(var0, var2, var3, var4);
            scanLevel = var0;
            scanAt = var5;
            scanCx = var2;
            scanCy = var3;
            scanCz = var4;
            if (!loggedFirst) {
               loggedFirst = true;
               HolofoteClient.LOG
                  .info(
                     "[holofote] recorte: {} livros perto da camera (varredura {} ms)",
                     blockBoxes.size(),
                     String.format("%.1f", (System.nanoTime() - var8) / 1000000.0)
                  );
            }
         }

         for (double[] var9 : blockBoxes) {
            add(var1, var9[0], var9[1], var9[2], var9[3], var9[4], var9[5]);
         }
      }
   }

   private static void scan(ClientLevel var0, int var1, int var2, int var3) {
      blockBoxes.clear();
      int var4 = var0.getSectionsCount();
      MutableBlockPos var5 = new MutableBlockPos();

      for (int var6 = -4; var6 <= 4; var6++) {
         for (int var7 = -4; var7 <= 4; var7++) {
            int var8 = var1 + var6;
            int var9 = var3 + var7;
            if (var0.hasChunk(var8, var9)) {
               LevelChunk var10 = var0.getChunk(var8, var9);

               for (Entry var12 : var10.getBlockEntities().entrySet()) {
                  if (var12.getValue() instanceof LecternBlockEntity var13) {
                     ItemStack var26 = var13.getBook();
                     if (var26 != null && !var26.isEmpty() && "livrosjogos".equals(BuiltInRegistries.ITEM.getKey(var26.getItem()).getNamespace())) {
                        BlockPos var15 = (BlockPos)var12.getKey();
                        blockBoxes.add(
                           new double[]{
                              var15.getX() + 0.05, var15.getY() + 0.45, var15.getZ() + 0.05, var15.getX() + 0.95, var15.getY() + 1.45, var15.getZ() + 0.95
                           }
                        );
                     }
                  }
               }

               for (int var23 = var2 - 4; var23 <= var2 + 4; var23++) {
                  int var24 = var0.getSectionIndexFromSectionY(var23);
                  if (var24 >= 0 && var24 < var4) {
                     LevelChunkSection var25 = var10.getSection(var24);
                     if (var25 != null && !var25.hasOnlyAir() && var25.maybeHas(LIVRO_STATE)) {
                        for (int var27 = 0; var27 < 16; var27++) {
                           for (int var28 = 0; var28 < 16; var28++) {
                              for (int var16 = 0; var16 < 16; var16++) {
                                 BlockState var17 = var25.getBlockState(var16, var27, var28);
                                 if (isLivro(var17.getBlock())) {
                                    int var18 = (var8 << 4) + var16;
                                    int var19 = (var23 << 4) + var27;
                                    int var20 = (var9 << 4) + var28;
                                    var5.set(var18, var19, var20);
                                    VoxelShape var21 = var17.getShape(var0, var5);
                                    AABB var22 = var21.isEmpty() ? new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 1.0) : var21.bounds();
                                    blockBoxes.add(
                                       new double[]{
                                          var18 + var22.minX - 0.03,
                                          var19 + var22.minY - 0.03,
                                          var20 + var22.minZ - 0.03,
                                          var18 + var22.maxX + 0.03,
                                          var19 + var22.maxY + 0.03,
                                          var20 + var22.maxZ + 0.03
                                       }
                                    );
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean isLivro(Block var0) {
      Boolean var1 = IS_LIVRO.get(var0);
      if (var1 == null) {
         var1 = "livrosjogos".equals(BuiltInRegistries.BLOCK.getKey(var0).getNamespace());
         IS_LIVRO.put(var0, var1);
      }

      return var1;
   }

   private static void add(Vec3 var0, double var1, double var3, double var5, double var7, double var9, double var11) {
      if (candN * 7 >= cand.length) {
         double var13 = dist2(var0, var1, var3, var5, var7, var9, var11);
         int var15 = -1;
         double var16 = var13;

         for (int var18 = 0; var18 < candN; var18++) {
            if (cand[var18 * 7] > var16) {
               var16 = cand[var18 * 7];
               var15 = var18;
            }
         }

         if (var15 >= 0) {
            put(var15, var13, var1, var3, var5, var7, var9, var11);
         }
      } else {
         put(candN++, dist2(var0, var1, var3, var5, var7, var9, var11), var1, var3, var5, var7, var9, var11);
      }
   }

   private static void put(int var0, double var1, double var3, double var5, double var7, double var9, double var11, double var13) {
      int var15 = var0 * 7;
      cand[var15] = var1;
      cand[var15 + 1] = var3;
      cand[var15 + 2] = var5;
      cand[var15 + 3] = var7;
      cand[var15 + 4] = var9;
      cand[var15 + 5] = var11;
      cand[var15 + 6] = var13;
   }

   private static double dist2(Vec3 var0, double var1, double var3, double var5, double var7, double var9, double var11) {
      double var13 = Math.max(0.0, Math.max(var1 - var0.x, var0.x - var7));
      double var15 = Math.max(0.0, Math.max(var3 - var0.y, var0.y - var9));
      double var17 = Math.max(0.0, Math.max(var5 - var0.z, var0.z - var11));
      return var13 * var13 + var15 * var15 + var17 * var17;
   }

   private static void pick(Vec3 var0) {
      int var1 = candN;
      boolean[] var2 = var1 > 48 ? new boolean[var1] : null;

      for (int var3 = 0; var3 < Math.min(var1, 48); var3++) {
         int var4 = var3;
         if (var2 != null) {
            var4 = -1;
            double var5 = Double.MAX_VALUE;

            for (int var7 = 0; var7 < var1; var7++) {
               if (!var2[var7] && cand[var7 * 7] < var5) {
                  var5 = cand[var7 * 7];
                  var4 = var7;
               }
            }

            var2[var4] = true;
         }

         int var8 = var4 * 7;
         MIN[var3 * 3] = (float)(cand[var8 + 1] - var0.x);
         MIN[var3 * 3 + 1] = (float)(cand[var8 + 2] - var0.y);
         MIN[var3 * 3 + 2] = (float)(cand[var8 + 3] - var0.z);
         MAX_[var3 * 3] = (float)(cand[var8 + 4] - var0.x);
         MAX_[var3 * 3 + 1] = (float)(cand[var8 + 5] - var0.y);
         MAX_[var3 * 3 + 2] = (float)(cand[var8 + 6] - var0.z);
         count = var3 + 1;
      }
   }
}
