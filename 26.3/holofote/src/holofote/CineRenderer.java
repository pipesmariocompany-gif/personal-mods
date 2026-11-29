package holofote;

import com.mojang.renderpearl.backend.opengl.GlStateManager;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL33C;

public final class CineRenderer {
   private static int progCine;
   private static int progBlur;
   private static int progUp;
   private static int progShadow;
   private static int noiseTex;
   private static int shadowTex;
   private static int shadowFbo;
   private static int shadowRes;
   private static int shadowSlots;
   private static int texA;
   private static int texB;
   private static int fboA;
   private static int fboB;
   private static int lowW;
   private static int lowH;
   public static volatile float gpuMs = -1.0F;
   private static volatile long lastDrawNanos;
   private static final int RING = 4;
   private static int[] qStart;
   private static int[] qEnd;
   private static final boolean[] Q_PENDING = new boolean[4];
   private static int qIdx;
   private static boolean timerOff;
   private static boolean timerActive;

   private CineRenderer() {
   }

   static int lowW() {
      return lowW;
   }

   static int lowH() {
      return lowH;
   }

   public static boolean recentlyMeasured() {
      return gpuMs >= 0.0F && System.nanoTime() - lastDrawNanos < 1500000000L;
   }

   private static void init() {
      String var0 = BeamRenderer.source("fullscreen.vsh");
      progCine = BeamRenderer.program(var0, BeamRenderer.source("cine.fsh"), "cine");
      progBlur = BeamRenderer.program(var0, BeamRenderer.source("cine_blur.fsh"), "cine_blur");
      progUp = BeamRenderer.program(var0, BeamRenderer.source("cine_up.fsh"), "cine_up");
      progShadow = BeamRenderer.program(var0, BeamRenderer.source("cine_shadow.fsh"), "cine_shadow");
      noiseTex = GL33C.glGenTextures();
      ByteBuffer var1 = BufferUtils.createByteBuffer(32768);
      Random var2 = new Random(1234567L);

      for (int var3 = 0; var3 < 32768; var3++) {
         var1.put(var3, (byte)var2.nextInt(256));
      }

      GlStateManager._activeTexture(33987);
      GL33C.glBindTexture(32879, noiseTex);
      GL33C.glTexImage3D(32879, 0, 33321, 32, 32, 32, 0, 6403, 5121, var1);
      GL33C.glTexParameteri(32879, 10241, 9729);
      GL33C.glTexParameteri(32879, 10240, 9729);
      GL33C.glTexParameteri(32879, 10242, 10497);
      GL33C.glTexParameteri(32879, 10243, 10497);
      GL33C.glTexParameteri(32879, 32882, 10497);
      GL33C.glTexParameteri(32879, 33084, 0);
      GL33C.glTexParameteri(32879, 33085, 0);
      GL33C.glBindTexture(32879, 0);
      HolofoteClient.LOG.info("[holofote] holofote shader: shaders cinematograficos compilados");
   }

   private static int newTex2D(int var0, int var1, int var2, int var3, int var4) {
      int var5 = GL33C.glGenTextures();
      GlStateManager._activeTexture(33984);
      GlStateManager._bindTexture(var5);
      GL33C.glTexImage2D(3553, 0, var0, var3, var4, 0, var1, var2, (ByteBuffer)null);
      GL33C.glTexParameteri(3553, 10241, 9728);
      GL33C.glTexParameteri(3553, 10240, 9728);
      GL33C.glTexParameteri(3553, 10242, 33071);
      GL33C.glTexParameteri(3553, 10243, 33071);
      GL33C.glTexParameteri(3553, 33085, 0);
      return var5;
   }

   private static int newFbo(int var0, String var1) {
      int var2 = GL33C.glGenFramebuffers();
      GlStateManager._glBindFramebuffer(36160, var2);
      GL33C.glFramebufferTexture2D(36160, 36064, 3553, var0, 0);
      int var3 = GL33C.glCheckFramebufferStatus(36160);
      if (var3 != 36053) {
         throw new IllegalStateException("framebuffer " + var1 + " incompleto: 0x" + Integer.toHexString(var3));
      } else {
         return var2;
      }
   }

   private static void ensureLow(int var0, int var1) {
      int var2 = Math.max(1, Math.min(var1, Math.round(var1 * Config.cineResolucao)));
      int var3 = Math.max(1, Math.round((float)var2 * var0 / var1));
      if (texA == 0 || var3 != lowW || var2 != lowH) {
         if (texA != 0) {
            GL33C.glDeleteFramebuffers(fboA);
            GL33C.glDeleteFramebuffers(fboB);
            GL33C.glDeleteTextures(texA);
            GL33C.glDeleteTextures(texB);
         }

         texA = newTex2D(34842, 6408, 5126, var3, var2);
         texB = newTex2D(34842, 6408, 5126, var3, var2);
         fboA = newFbo(texA, "luz A");
         fboB = newFbo(texB, "luz B");
         lowW = var3;
         lowH = var2;
         HolofoteClient.LOG.info("[holofote] holofote shader: tela {}x{} -> luz {}x{}", new Object[]{var0, var1, var3, var2});
      }
   }

   private static void ensureShadow(int var0, int var1) {
      int var2 = Math.max(var1, shadowSlots);
      if (shadowTex == 0 || var0 != shadowRes || var2 != shadowSlots) {
         if (shadowTex != 0) {
            GL33C.glDeleteFramebuffers(shadowFbo);
            GL33C.glDeleteTextures(shadowTex);
         }

         shadowTex = newTex2D(33326, 6403, 5126, var0, var0 * var2);
         shadowFbo = newFbo(shadowTex, "sombra");
         shadowRes = var0;
         shadowSlots = var2;
      }
   }

   static void draw(
      Minecraft var0,
      CameraRenderState var1,
      List<Lights.Light> var2,
      int var3,
      int var4,
      int var5,
      int var6,
      Matrix4f var7,
      boolean var8,
      boolean var9,
      float var10,
      float var11
   ) {
      if (progCine == 0) {
         init();
      }

      timerBegin();
      Vec3 var12 = var1.pos;
      boolean var13 = Config.sombra && Config.cineSombra > 0;
      ensureLow(var5, var6);
      if (var13) {
         ensureShadow(Config.cineSombraRes, Math.max(1, var3));
      }

      GlStateManager._disableBlend(0);
      GlStateManager._disableDepthTest();
      GlStateManager._depthMask(false);
      GlStateManager._disableCull();
      GlStateManager._disableScissorTest();
      GlStateManager._colorMask(15);
      GL33C.glBindVertexArray(BeamRenderer.vao);
      if (var13) {
         int var14 = progShadow;
         GL33C.glUseProgram(var14);
         GlStateManager._glBindFramebuffer(36160, shadowFbo);
         GlStateManager._activeTexture(33985);
         GL33C.glBindSampler(1, 0);
         GL33C.glBindTexture(32879, BeamRenderer.occTex);
         GL33C.glUniform1i(BeamRenderer.loc(var14, "uOcc"), 1);
         GL33C.glUniform1i(BeamRenderer.loc(var14, "uSlot"), 128);
         GL33C.glUniform1f(BeamRenderer.loc(var14, "uShadowRes"), shadowRes);
         GL33C.glUniform1i(BeamRenderer.loc(var14, "uShadowSteps"), Config.cineSombra);
         lightUniforms(var14, var2, var3, var12, var11);

         for (int var15 = 0; var15 < var3; var15++) {
            if (Occupancy.SLOTS_STATE[var15].valid) {
               GL33C.glUniform1i(BeamRenderer.loc(var14, "uK"), var15);
               GlStateManager._viewport(0, var15 * shadowRes, shadowRes, shadowRes);
               GL33C.glDrawArrays(4, 0, 3);
            }
         }

         GL33C.glBindTexture(32879, 0);
      }

      int var16 = progCine;
      GL33C.glUseProgram(var16);
      GlStateManager._glBindFramebuffer(36160, fboA);
      GlStateManager._viewport(0, 0, lowW, lowH);
      BeamRenderer.bind2D(0, var4);
      GL33C.glBindSampler(0, BeamRenderer.depthSampler);
      BeamRenderer.bind2D(2, var13 ? shadowTex : 0);
      GlStateManager._activeTexture(33987);
      GL33C.glBindSampler(3, 0);
      GL33C.glBindTexture(32879, noiseTex);
      GL33C.glUniform1i(BeamRenderer.loc(var16, "uDepth"), 0);
      GL33C.glUniform1i(BeamRenderer.loc(var16, "uShadow"), 2);
      GL33C.glUniform1i(BeamRenderer.loc(var16, "uNoise"), 3);
      GL33C.glUniform1f(BeamRenderer.loc(var16, "uShadowRes"), shadowRes);
      GL33C.glUniform1i(BeamRenderer.loc(var16, "uShadowOn"), var13 ? 1 : 0);
      GL33C.glUniform2f(BeamRenderer.loc(var16, "uLowSize"), lowW, lowH);
      BeamRenderer.mat(BeamRenderer.loc(var16, "uInvViewProj"), var7);
      GL33C.glUniform1i(BeamRenderer.loc(var16, "uZeroToOne"), var8 ? 1 : 0);
      GL33C.glUniform1f(BeamRenderer.loc(var16, "uSkyDepth"), var9 ? 0.0F : 1.0F);
      GL33C.glUniform1f(BeamRenderer.loc(var16, "uRayZ"), var10);
      GL33C.glUniform3f(BeamRenderer.loc(var16, "uCamFrac"), mod64(var12.x), mod64(var12.y), mod64(var12.z));
      GL33C.glUniform1f(BeamRenderer.loc(var16, "uTime"), worldSeconds(var0));
      GL33C.glUniform1i(BeamRenderer.loc(var16, "uSteps"), Config.cineAmostras);
      GL33C.glUniform1f(BeamRenderer.loc(var16, "uSpot"), Config.mancha);
      lightUniforms(var16, var2, var3, var12, var11);
      GL33C.glDrawArrays(4, 0, 3);
      GL33C.glBindTexture(32879, 0);
      if (Config.cineSuavizar > 0) {
         var16 = progBlur;
         GL33C.glUseProgram(var16);
         GL33C.glUniform1i(BeamRenderer.loc(var16, "uSrc"), 0);
         GL33C.glUniform2f(BeamRenderer.loc(var16, "uLowSize"), lowW, lowH);

         for (int var19 = 0; var19 < Config.cineSuavizar; var19++) {
            GlStateManager._glBindFramebuffer(36160, fboB);
            BeamRenderer.bind2D(0, texA);
            GL33C.glUniform2f(BeamRenderer.loc(var16, "uDir"), 1.0F, 0.0F);
            GL33C.glDrawArrays(4, 0, 3);
            GlStateManager._glBindFramebuffer(36160, fboA);
            BeamRenderer.bind2D(0, texB);
            GL33C.glUniform2f(BeamRenderer.loc(var16, "uDir"), 0.0F, 1.0F);
            GL33C.glDrawArrays(4, 0, 3);
         }
      }

      GlStateManager._glBindFramebuffer(36160, BeamRenderer.mainFbo);
      GlStateManager._viewport(0, 0, var5, var6);
      GlStateManager._enableBlend(0);
      GlStateManager._blendEquationSeparate(32774, 32774);
      GlStateManager._blendFuncSeparate(1, 1, 0, 1);
      var16 = progUp;
      GL33C.glUseProgram(var16);
      BeamRenderer.bind2D(0, texA);
      BeamRenderer.bind2D(1, var4);
      GL33C.glBindSampler(1, BeamRenderer.depthSampler);
      GL33C.glUniform1i(BeamRenderer.loc(var16, "uLow"), 0);
      GL33C.glUniform1i(BeamRenderer.loc(var16, "uDepth"), 1);
      GL33C.glUniform2f(BeamRenderer.loc(var16, "uLowSize"), lowW, lowH);
      GL33C.glUniform2f(BeamRenderer.loc(var16, "uFullSize"), var5, var6);
      BeamRenderer.mat(BeamRenderer.loc(var16, "uInvViewProj"), var7);
      GL33C.glUniform1i(BeamRenderer.loc(var16, "uZeroToOne"), var8 ? 1 : 0);
      GL33C.glUniform1f(BeamRenderer.loc(var16, "uSkyDepth"), var9 ? 0.0F : 1.0F);
      Highlights.update(var12);
      int var20 = Highlights.count;
      GL33C.glUniform1i(BeamRenderer.loc(var16, "uBoxCount"), var20);
      if (var20 > 0) {
         BeamRenderer.BOX_MIN.clear();
         BeamRenderer.BOX_MIN.put(Highlights.MIN, 0, var20 * 3).flip();
         BeamRenderer.BOX_MAX.clear();
         BeamRenderer.BOX_MAX.put(Highlights.MAX_, 0, var20 * 3).flip();
         GL33C.glUniform3fv(BeamRenderer.loc(var16, "uBoxMin"), BeamRenderer.BOX_MIN);
         GL33C.glUniform3fv(BeamRenderer.loc(var16, "uBoxMax"), BeamRenderer.BOX_MAX);
      }

      GL33C.glDrawArrays(4, 0, 3);
      timerEnd();
      lastDrawNanos = System.nanoTime();
   }

   private static void lightUniforms(int var0, List<Lights.Light> var1, int var2, Vec3 var3, float var4) {
      for (int var5 = 0; var5 < var2; var5++) {
         Lights.Light var6 = (Lights.Light)var1.get(var5);
         Occupancy.Slot var7 = Occupancy.SLOTS_STATE[var5];
         GL33C.glUniform4f(
            BeamRenderer.loc(var0, "uPosRange[" + var5 + "]"), (float)(var6.x() - var3.x), (float)(var6.y() - var3.y), (float)(var6.z() - var3.z), var6.range()
         );
         GL33C.glUniform4f(
            BeamRenderer.loc(var0, "uDirCos[" + var5 + "]"), var6.dx(), var6.dy(), var6.dz(), (float)Math.cos(Math.toRadians(var6.halfAngleDeg()))
         );
         GL33C.glUniform4f(BeamRenderer.loc(var0, "uColor[" + var5 + "]"), var6.r(), var6.g(), var6.b(), var6.intensity() * var4);
         GL33C.glUniform4f(BeamRenderer.loc(var0, "uExtra[" + var5 + "]"), var6.softness(), var6.density(), var6.anisotropy(), var6.dust());
         GL33C.glUniform4f(BeamRenderer.loc(var0, "uExtra2[" + var5 + "]"), var6.halo(), 0.0F, 0.0F, 0.0F);
         GL33C.glUniform4f(
            BeamRenderer.loc(var0, "uGridMin[" + var5 + "]"),
            (float)(var7.ox - var3.x),
            (float)(var7.oy - var3.y),
            (float)(var7.oz - var3.z),
            var7.valid && Config.sombra ? 1.0F : 0.0F
         );
         GL33C.glUniform4f(BeamRenderer.loc(var0, "uGridDim[" + var5 + "]"), var7.nx, var7.ny, var7.nz, 0.0F);
      }

      GL33C.glUniform1i(BeamRenderer.loc(var0, "uCount"), var2);
   }

   private static float mod64(double var0) {
      double var2 = var0 % 64.0;
      return (float)(var2 < 0.0 ? var2 + 64.0 : var2);
   }

   private static float worldSeconds(Minecraft var0) {
      if (var0.level == null) {
         return 0.0F;
      } else {
         long var1 = var0.level.getGameTime() % 72000L;
         float var3 = var0.getDeltaTracker().getGameTimeDeltaPartialTick(false);
         return ((float)var1 + var3) / 20.0F;
      }
   }

   private static void timerBegin() {
      timerActive = false;
      if (!timerOff) {
         try {
            if (qStart == null) {
               qStart = new int[4];
               qEnd = new int[4];

               for (int var0 = 0; var0 < 4; var0++) {
                  qStart[var0] = GL33C.glGenQueries();
                  qEnd[var0] = GL33C.glGenQueries();
               }
            }

            for (int var7 = 0; var7 < 4; var7++) {
               if (Q_PENDING[var7] && GL33C.glGetQueryObjecti(qEnd[var7], 34919) != 0) {
                  long var1 = GL33C.glGetQueryObjecti64(qStart[var7], 34918);
                  long var3 = GL33C.glGetQueryObjecti64(qEnd[var7], 34918);
                  Q_PENDING[var7] = false;
                  float var5 = Math.max(0.0F, (float)(var3 - var1) / 1000000.0F);
                  gpuMs = gpuMs < 0.0F ? var5 : gpuMs * 0.85F + var5 * 0.15F;
               }
            }

            if (Q_PENDING[qIdx]) {
               return;
            }

            GL33C.glQueryCounter(qStart[qIdx], 36392);
            timerActive = true;
            timerCheck();
         } catch (Throwable var6) {
            timerFail(var6.toString());
         }
      }
   }

   private static void timerEnd() {
      if (timerActive && !timerOff) {
         try {
            GL33C.glQueryCounter(qEnd[qIdx], 36392);
            Q_PENDING[qIdx] = true;
            qIdx = (qIdx + 1) % 4;
            timerCheck();
         } catch (Throwable var1) {
            timerFail(var1.toString());
         }
      }
   }

   private static void timerCheck() {
      int var0 = GL33C.glGetError();
      if (var0 != 0) {
         timerFail("erro de OpenGL 0x" + Integer.toHexString(var0));
      }
   }

   private static void timerFail(String var0) {
      timerOff = true;
      timerActive = false;
      gpuMs = -1.0F;
      int var1 = 0;

      while (var1 < 16 && GL33C.glGetError() != 0) {
         var1++;
      }

      HolofoteClient.LOG.warn("[holofote] medidor de custo na GPU desligado ({}); a luz continua", var0);
   }
}
