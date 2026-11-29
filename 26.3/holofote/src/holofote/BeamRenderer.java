package holofote;

import com.mojang.renderpearl.backend.opengl.GlStateManager;
import com.mojang.renderpearl.backend.opengl.GlTexture;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import holofote.block.LampSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.PointerBuffer;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.opengl.GLCapabilities;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class BeamRenderer {
   private static boolean broken;
   private static boolean brokenShader;
   private static boolean checkedBackend;
   private static boolean glBackend;
   private static int progBeam;
   private static int progUp;
   static int vao;
   static int depthSampler;
   static int occTex;
   private static int lowTex;
   private static int lowFbo;
   private static int lowW;
   private static int lowH;
   static int mainFbo;
   private static int mainColorId;
   private static int mainW;
   private static int mainH;
   private static GpuTexture mainColor;
   private static int reuseLogs;
   private static Object loggedLevel;
   private static int framesOk;
   private static int framesOkShader;
   private static boolean shaderPass;
   private static final Map<Integer, Map<String, Integer>> UNIFORMS = new HashMap<>();
   private static boolean lastZeroToOne;
   private static boolean lastReverse;
   private static boolean loggedClip;
   private static volatile boolean diagRequested;
   private static int diagFbo;
   private static final int[] PACK_SAVED = new int[5];
   private static boolean loggedPack;
   private static final FloatBuffer MAT = BufferUtils.createFloatBuffer(16);
   static final FloatBuffer BOX_MIN = BufferUtils.createFloatBuffer(144);
   static final FloatBuffer BOX_MAX = BufferUtils.createFloatBuffer(144);
   private static final int UNITS = 4;
   private static final IntBuffer SAVE_INTS = BufferUtils.createIntBuffer(16);
   private static final ByteBuffer SAVE_BOOLS = BufferUtils.createByteBuffer(16);

   private BeamRenderer() {
   }

   public static boolean isBroken() {
      return broken;
   }

   private static boolean available() {
      if (broken) {
         return false;
      } else {
         if (!checkedBackend) {
            checkedBackend = true;

            try {
               String var0 = RenderSystem.getDevice().getDeviceInfo().backendName();
               glBackend = var0 != null && !var0.toLowerCase().contains("vulkan");
               HolofoteClient.LOG.info("[holofote] backend grafico = {}", var0);
               if (!glBackend) {
                  HolofoteClient.LOG.warn("[holofote] so funciona com OpenGL; luz desligada");
               }
            } catch (Throwable var1) {
               glBackend = false;
               HolofoteClient.LOG.warn("[holofote] nao consegui ver o backend grafico; luz desligada", var1);
            }
         }

         return glBackend;
      }
   }

   public static void render(CameraRenderState var0, boolean var1) {
      if (var0 == null || var0.pos == null || var0.projectionMatrix == null) {
         return;
      }
      List<Lights.Light> var2 = Lights.current(var0.pos);
      if (!var2.isEmpty()) {
         if (available()) {
            if (!var1 || !brokenShader) {
               BeamRenderer.Saved var3 = new BeamRenderer.Saved();
               drainErrors();
               shaderPass = var1;

               try {
                  var3.save();
                  if (progBeam == 0) {
                     init();
                  }

                  draw(var0, var2);
                  int var4 = GL33C.glGetError();
                  if (var4 != 0) {
                     throw new IllegalStateException("erro de OpenGL 0x" + Integer.toHexString(var4));
                  }

                  if (var1) {
                     if (framesOkShader++ == 0) {
                        HolofoteClient.LOG
                           .info(
                              "[holofote] holofote shader: primeiro quadro desenhado ok ({}x{} -> {}x{}, profundidade 0..1={}, invertida={})",
                              new Object[]{mainW, mainH, CineRenderer.lowW(), CineRenderer.lowH(), lastZeroToOne, lastReverse}
                           );
                     }
                  } else if (framesOk++ == 0) {
                     HolofoteClient.LOG
                        .info(
                           "[holofote] holofote vanilla: primeiro quadro desenhado ok ({}x{} -> {}x{}, profundidade 0..1={}, invertida={})",
                           new Object[]{mainW, mainH, lowW, lowH, lastZeroToOne, lastReverse}
                        );
                  }
               } catch (Throwable var13) {
                  if (var1) {
                     brokenShader = true;
                     HolofoteClient.LOG.error("[holofote] holofote shader desligado por erro (o vanilla continua): {}", var13.toString(), var13);
                  } else {
                     broken = true;
                     HolofoteClient.LOG.error("[holofote] luz desligada por erro: {}", var13.toString(), var13);
                  }
               } finally {
                  try {
                     var3.restore();
                  } catch (Throwable var12) {
                     broken = true;
                     HolofoteClient.LOG.error("[holofote] erro restaurando o estado do OpenGL", var12);
                  }
               }
            }
         }
      }
   }

   private static void drainErrors() {
      int var0 = 0;

      while (var0 < 16 && GL33C.glGetError() != 0) {
         var0++;
      }
   }

   private static void init() {
      String var0 = source("fullscreen.vsh");
      progBeam = program(var0, source("beam.fsh"), "beam");
      progUp = program(var0, source("upscale.fsh"), "upscale");
      vao = GL33C.glGenVertexArrays();
      depthSampler = GL33C.glGenSamplers();
      GL33C.glSamplerParameteri(depthSampler, 10241, 9728);
      GL33C.glSamplerParameteri(depthSampler, 10240, 9728);
      GL33C.glSamplerParameteri(depthSampler, 10242, 33071);
      GL33C.glSamplerParameteri(depthSampler, 10243, 33071);
      GL33C.glSamplerParameteri(depthSampler, 34892, 0);
      occTex = GL33C.glGenTextures();
      GlStateManager._activeTexture(33985);
      GL33C.glBindTexture(32879, occTex);
      GL33C.glTexImage3D(32879, 0, 33321, 128, 128, 1024, 0, 6403, 5121, (ByteBuffer)null);
      GL33C.glTexParameteri(32879, 10241, 9728);
      GL33C.glTexParameteri(32879, 10240, 9728);
      GL33C.glTexParameteri(32879, 10242, 33071);
      GL33C.glTexParameteri(32879, 10243, 33071);
      GL33C.glTexParameteri(32879, 32882, 33071);
      GL33C.glTexParameteri(32879, 33084, 0);
      GL33C.glTexParameteri(32879, 33085, 0);
      GL33C.glBindTexture(32879, 0);
      HolofoteClient.LOG.info("[holofote] shaders compilados");
   }

   static String source(String var0) {
      String var1 = "/assets/holofote/shaders/" + var0;

      try {
         String var3;
         try (InputStream var2 = BeamRenderer.class.getResourceAsStream(var1)) {
            if (var2 == null) {
               throw new IllegalStateException("shader nao encontrado: " + var1);
            }

            var3 = new String(var2.readAllBytes(), StandardCharsets.UTF_8);
         }

         return var3;
      } catch (IOException var7) {
         throw new IllegalStateException("nao consegui ler " + var1, var7);
      }
   }

   private static int shader(int var0, String var1, String var2) {
      int var3 = GL33C.glCreateShader(var0);
      shaderSource(var3, var1);
      GL33C.glCompileShader(var3);
      if (GL33C.glGetShaderi(var3, 35713) == 0) {
         String var4 = GL33C.glGetShaderInfoLog(var3, 8192);
         GL33C.glDeleteShader(var3);
         throw new IllegalStateException("shader " + var2 + " nao compilou: " + var4);
      } else {
         return var3;
      }
   }

   private static void shaderSource(int var0, String var1) {
      byte[] var2 = var1.getBytes(StandardCharsets.UTF_8);
      ByteBuffer var3 = MemoryUtil.memCalloc(var2.length + 64);

      try {
         MemoryStack var4 = MemoryStack.stackPush();

         try {
            var3.put(0, var2);
            PointerBuffer var5 = var4.mallocPointer(1);
            var5.put(0, MemoryUtil.memAddress0(var3));
            GL33C.nglShaderSource(var0, 1, var5.address0(), 0L);
         } catch (Throwable var12) {
            if (var4 != null) {
               try {
                  var4.close();
               } catch (Throwable var11) {
                  var12.addSuppressed(var11);
               }
            }

            throw var12;
         }

         if (var4 != null) {
            var4.close();
         }
      } finally {
         MemoryUtil.memFree(var3);
      }
   }

   static int program(String var0, String var1, String var2) {
      int var3 = shader(35633, var0, var2 + ".vsh");
      int var4 = shader(35632, var1, var2 + ".fsh");
      int var5 = GL33C.glCreateProgram();
      GL33C.glAttachShader(var5, var3);
      GL33C.glAttachShader(var5, var4);
      GL33C.glBindFragDataLocation(var5, 0, "fragColor");
      GL33C.glLinkProgram(var5);
      GL33C.glDetachShader(var5, var3);
      GL33C.glDetachShader(var5, var4);
      GL33C.glDeleteShader(var3);
      GL33C.glDeleteShader(var4);
      if (GL33C.glGetProgrami(var5, 35714) == 0) {
         String var6 = GL33C.glGetProgramInfoLog(var5, 8192);
         GL33C.glDeleteProgram(var5);
         throw new IllegalStateException("programa " + var2 + " nao linkou: " + var6);
      } else {
         UNIFORMS.put(var5, new HashMap<>());
         return var5;
      }
   }

   static int loc(int var0, String var1) {
      return UNIFORMS.get(var0).computeIfAbsent(var1, var1x -> GL33C.glGetUniformLocation(var0, var1x));
   }

   private static void ensureTargets(int var0, int var1) {
      int var2 = Math.max(1, Math.min(var1, Config.linhas));
      int var3 = Math.max(1, Math.round((float)var2 * var0 / var1));
      if (lowTex == 0 || var3 != lowW || var2 != lowH) {
         if (lowTex == 0) {
            lowTex = GL33C.glGenTextures();
            lowFbo = GL33C.glGenFramebuffers();
         }

         GlStateManager._activeTexture(33984);
         GlStateManager._bindTexture(lowTex);
         GL33C.glTexImage2D(3553, 0, 34842, var3, var2, 0, 6408, 5126, (ByteBuffer)null);
         GL33C.glTexParameteri(3553, 10241, 9728);
         GL33C.glTexParameteri(3553, 10240, 9728);
         GL33C.glTexParameteri(3553, 10242, 33071);
         GL33C.glTexParameteri(3553, 10243, 33071);
         GL33C.glTexParameteri(3553, 33085, 0);
         GlStateManager._bindTexture(0);
         GlStateManager._glBindFramebuffer(36160, lowFbo);
         GL33C.glFramebufferTexture2D(36160, 36064, 3553, lowTex, 0);
         checkFbo("baixa resolucao");
         lowW = var3;
         lowH = var2;
         HolofoteClient.LOG.info("[holofote] tamanho da luz: tela {}x{} -> luz {}x{}", new Object[]{var0, var1, var3, var2});
      }
   }

   private static void attachScreen(GpuTexture var0, int var1, int var2) {
      int var3 = glId(var0);
      boolean var4 = mainFbo == 0 || var0 != mainColor || var3 != mainColorId || var1 != mainW || var2 != mainH;
      if (mainFbo == 0) {
         mainFbo = GL33C.glGenFramebuffers();
      } else if (var0 != mainColor && var3 == mainColorId && var1 == mainW && var2 == mainH && reuseLogs < 20) {
         reuseLogs++;
         HolofoteClient.LOG.info("[holofote] o jogo recriou a tela com o mesmo numero de textura ({}, {}x{}): religada", new Object[]{var3, var1, var2});
      }

      GlStateManager._glBindFramebuffer(36160, mainFbo);
      GL33C.glFramebufferTexture2D(36160, 36064, 3553, var3, 0);
      if (var4) {
         checkFbo("tela");
      }

      mainColor = var0;
      mainColorId = var3;
      mainW = var1;
      mainH = var2;
   }

   private static boolean clipZeroToOne(boolean var0) {
      boolean var1 = var0;

      try {
         GLCapabilities var2 = GL.getCapabilities();
         if (var2.OpenGL45 || var2.GL_ARB_clip_control) {
            var1 = GL33C.glGetInteger(37725) == 37727;
         }
      } catch (Throwable var3) {
         var1 = var0;
      }

      if (var1 != var0 && !loggedClip) {
         loggedClip = true;
         HolofoteClient.LOG.info("[holofote] profundidade: o GL diz 0..1={} mas o jogo diz {}; usando o do GL", var1, var0);
      }

      return var1;
   }

   private static void checkFbo(String var0) {
      int var1 = GL33C.glCheckFramebufferStatus(36160);
      if (var1 != 36053) {
         throw new IllegalStateException("framebuffer " + var0 + " incompleto: 0x" + Integer.toHexString(var1));
      }
   }

   private static int glId(GpuTexture var0) {
      if (var0 instanceof GlTexture var1) {
         return var1.glId();
      } else {
         throw new IllegalStateException("textura do jogo nao e OpenGL: " + (var0 == null ? "null" : var0.getClass().getName()));
      }
   }

   /** As luzes de um estilo; as do outro ficam na lista, apagadas, pra nao mudar a ordem das sombras. */
   private static List<Lights.Light> ofStyle(List<Lights.Light> lights, int style, boolean shaderPass) {
      int auto = shaderPass ? LampSettings.CINEMA : LampSettings.PSX;
      return lights.stream().map(l -> (l.style() == Lights.AUTO ? auto : l.style()) == style ? l : l.dark()).toList();
   }

   private static boolean anyLit(List<Lights.Light> lights) {
      return lights.stream().anyMatch(l -> l.intensity() > 0.0F);
   }

   private static void draw(CameraRenderState var0, List<Lights.Light> var1) {
      Minecraft var2 = Minecraft.getInstance();
      RenderTarget var3 = var2.gameRenderer.mainRenderTarget();
      int var4 = var3.width;
      int var5 = var3.height;
      int var6 = glId(var3.getDepthTexture());
      ensureTargets(var4, var5);
      attachScreen(var3.getColorTexture(), var4, var5);
      if (var2.level != loggedLevel) {
         loggedLevel = var2.level;
         framesOk = 0;
         framesOkShader = 0;
      }

      Matrix4f var7 = new Matrix4f(var0.projectionMatrix);
      Matrix4f var8 = new Matrix4f(var7).mul(var0.viewRotationMatrix).invert();
      boolean var9 = clipZeroToOne(RenderSystem.getDevice().getDeviceInfo().isZZeroToOne());
      Vector4f var10 = var7.transform(new Vector4f(0.0F, 0.0F, -1.0F, 1.0F));
      Vector4f var11 = var7.transform(new Vector4f(0.0F, 0.0F, -1000.0F, 1.0F));
      boolean var12 = var10.z / var10.w > var11.z / var11.w;
      lastZeroToOne = var9;
      lastReverse = var12;
      float var13 = shaderPass ? Config.forcaShader : 1.0F;
      Vec3 var14 = var0.pos;
      int var15 = Math.min(8, var1.size());
      Occupancy.update(var1.subList(0, var15), var2.level);
      GL33C.glBindBuffer(35052, 0);
      GL33C.glPixelStorei(3317, 1);
      GL33C.glPixelStorei(3314, 0);
      GL33C.glPixelStorei(32878, 0);
      GL33C.glPixelStorei(3315, 0);
      GL33C.glPixelStorei(3316, 0);
      GL33C.glPixelStorei(32877, 0);

      for (int var16 = 0; var16 < var15; var16++) {
         Occupancy.Slot var17 = Occupancy.SLOTS_STATE[var16];
         byte[] var18 = var17.pending;
         if (var18 != null) {
            var17.pending = null;
            ByteBuffer var19 = MemoryUtil.memAlloc(var18.length);

            try {
               var19.put(var18).flip();
               GlStateManager._activeTexture(33985);
               GL33C.glBindTexture(32879, occTex);
               GL33C.glTexSubImage3D(32879, 0, 0, 0, var16 * 128, var17.nx, var17.ny, var17.nz, 6403, 5121, var19);
            } finally {
               MemoryUtil.memFree(var19);
            }
         }
      }

      List<Lights.Light> cinema = ofStyle(var1.subList(0, var15), LampSettings.CINEMA, shaderPass);
      List<Lights.Light> psx = ofStyle(var1.subList(0, var15), LampSettings.PSX, shaderPass);
      if (anyLit(cinema)) {
         CineRenderer.draw(var2, var0, cinema, var15, var6, var4, var5, var8, var9, var12, var10.z / var10.w, var13);
         if (diagRequested) {
            diagRequested = false;
            HolofoteClient.LOG
               .info(
                  "[holofote] diag (shader): tela {}x{}, luz {}x{}, amostras {}, sombra {} passos / {} px, suavizar {}, GPU {} ms, 0..1={}, invertida={}",
                  new Object[]{
                     var4,
                     var5,
                     CineRenderer.lowW(),
                     CineRenderer.lowH(),
                     Config.cineAmostras,
                     Config.cineSombra,
                     Config.cineSombraRes,
                     Config.cineSuavizar,
                     String.format(Locale.ROOT, "%.2f", CineRenderer.gpuMs),
                     var9,
                     var12
                  }
               );
         }
      }

      if (anyLit(psx)) {
         var1 = psx;
         GlStateManager._glBindFramebuffer(36160, lowFbo);
         GlStateManager._viewport(0, 0, lowW, lowH);
         GlStateManager._disableBlend(0);
         GlStateManager._disableDepthTest();
         GlStateManager._depthMask(false);
         GlStateManager._disableCull();
         GlStateManager._disableScissorTest();
         GlStateManager._colorMask(15);
         int var35 = progBeam;
         GL33C.glUseProgram(var35);
         bind2D(0, var6);
         GL33C.glBindSampler(0, depthSampler);
         GL33C.glUniform1i(loc(var35, "uDepth"), 0);
         GL33C.glUniform2f(loc(var35, "uLowSize"), lowW, lowH);
         mat(loc(var35, "uInvViewProj"), var8);
         GL33C.glUniform1i(loc(var35, "uZeroToOne"), var9 ? 1 : 0);
         GL33C.glUniform1f(loc(var35, "uSkyDepth"), var12 ? 0.0F : 1.0F);
         GL33C.glUniform1f(loc(var35, "uRayZ"), var10.z / var10.w);
         GlStateManager._activeTexture(33985);
         GL33C.glBindSampler(1, 0);
         GL33C.glBindTexture(32879, occTex);
         GL33C.glUniform1i(loc(var35, "uOcc"), 1);
         GL33C.glUniform1i(loc(var35, "uSlot"), 128);

         for (int var37 = 0; var37 < var15; var37++) {
            Lights.Light var39 = (Lights.Light)var1.get(var37);
            Occupancy.Slot var41 = Occupancy.SLOTS_STATE[var37];
            GL33C.glUniform4f(
               loc(var35, "uGridMin[" + var37 + "]"),
               (float)(var41.ox - var14.x),
               (float)(var41.oy - var14.y),
               (float)(var41.oz - var14.z),
               var41.valid && Config.sombra ? 1.0F : 0.0F
            );
            GL33C.glUniform4f(loc(var35, "uGridDim[" + var37 + "]"), var41.nx, var41.ny, var41.nz, 0.0F);
            GL33C.glUniform4f(
               loc(var35, "uPosRange[" + var37 + "]"), (float)(var39.x() - var14.x), (float)(var39.y() - var14.y), (float)(var39.z() - var14.z), var39.range()
            );
            GL33C.glUniform4f(loc(var35, "uDirCos[" + var37 + "]"), var39.dx(), var39.dy(), var39.dz(), (float)Math.cos(Math.toRadians(var39.halfAngleDeg())));
            GL33C.glUniform4f(loc(var35, "uColor[" + var37 + "]"), var39.r(), var39.g(), var39.b(), var39.intensity() * var13);
            GL33C.glUniform4f(loc(var35, "uExtra[" + var37 + "]"), var39.softness(), var39.halo(), var39.density() / Lights.DENSIDADE, var39.dust());
            lampOnScreen(var35, var37, var7, var0, var39, var14);
         }

         GL33C.glUniform1i(loc(var35, "uCount"), var15);
         GL33C.glUniform1i(loc(var35, "uSteps"), Config.amostras);
         GL33C.glUniform1f(loc(var35, "uLevels"), Config.niveis);
         GL33C.glUniform1f(loc(var35, "uDither"), Config.dither);
         GL33C.glUniform1f(loc(var35, "uFog"), Config.neblina);
         GL33C.glUniform1f(loc(var35, "uSpot"), Config.mancha);
         GL33C.glUniform1f(loc(var35, "uGlow"), Config.brilho);
         GL33C.glUniform3f(loc(var35, "uCamMod"), mod64(var14.x), mod64(var14.y), mod64(var14.z));
         GL33C.glUniform1f(loc(var35, "uTime"), var2.level == null ? 0.0F : (var2.level.getGameTime() % 72000L) / 20.0F);
         GL33C.glBindVertexArray(vao);
         GL33C.glDrawArrays(4, 0, 3);
         GlStateManager._activeTexture(33985);
         GL33C.glBindTexture(32879, 0);
         boolean var38 = diagRequested;
         float[] var40 = null;
         if (var38) {
            diagRequested = false;
            packBegin();

            try {
               diagnose(var0, var1, var6, var4, var5, var9, var12, var10.z / var10.w);
               var40 = readColor(mainFbo, var4 / 2, var5 / 2);
            } finally {
               packEnd();
            }
         }

         GlStateManager._glBindFramebuffer(36160, mainFbo);
         GlStateManager._viewport(0, 0, var4, var5);
         GlStateManager._enableBlend(0);
         GlStateManager._blendEquationSeparate(32774, 32774);
         GlStateManager._blendFuncSeparate(1, 1, 0, 1);
         var35 = progUp;
         GL33C.glUseProgram(var35);
         bind2D(0, lowTex);
         GL33C.glUniform1i(loc(var35, "uLow"), 0);
         GL33C.glUniform2f(loc(var35, "uLowSize"), lowW, lowH);
         GL33C.glUniform2f(loc(var35, "uFullSize"), var4, var5);
         Highlights.update(var14);
         bind2D(1, var6);
         GL33C.glBindSampler(1, depthSampler);
         GL33C.glUniform1i(loc(var35, "uDepth"), 1);
         mat(loc(var35, "uInvViewProj"), var8);
         GL33C.glUniform1i(loc(var35, "uZeroToOne"), var9 ? 1 : 0);
         GL33C.glUniform1f(loc(var35, "uSkyDepth"), var12 ? 0.0F : 1.0F);
         int var42 = Highlights.count;
         GL33C.glUniform1i(loc(var35, "uBoxCount"), var42);
         if (var42 > 0) {
            BOX_MIN.clear();
            BOX_MIN.put(Highlights.MIN, 0, var42 * 3).flip();
            BOX_MAX.clear();
            BOX_MAX.put(Highlights.MAX_, 0, var42 * 3).flip();
            GL33C.glUniform3fv(loc(var35, "uBoxMin"), BOX_MIN);
            GL33C.glUniform3fv(loc(var35, "uBoxMax"), BOX_MAX);
         }

         GL33C.glDrawArrays(4, 0, 3);
         if (var38) {
            packBegin();

            float[] var20;
            try {
               var20 = readColor(mainFbo, var4 / 2, var5 / 2);
            } finally {
               packEnd();
            }

            HolofoteClient.LOG
               .info(
                  "[holofote] diag: cor no centro da tela antes {} depois {} (alvo {}x{}, fbo do jogo {})",
                  new Object[]{fmt(var40), fmt(var20), var4, var5, GL33C.glGetInteger(36006)}
               );
         }
      }
   }

   /** Onde a lampada cai na textura pequena (pro brilho em estrela do PSX); w = 0 quando esta atras da camera. */
   private static void lampOnScreen(int program, int k, Matrix4f projection, CameraRenderState camera, Lights.Light light, Vec3 eye) {
      Vector4f clip = new Vector4f((float)(light.x() - eye.x), (float)(light.y() - eye.y), (float)(light.z() - eye.z), 1.0F);
      new Matrix4f(projection).mul(camera.viewRotationMatrix).transform(clip);
      boolean front = clip.w > 0.05F;
      GL33C.glUniform4f(
         loc(program, "uLampPx[" + k + "]"),
         front ? (clip.x / clip.w * 0.5F + 0.5F) * lowW : 0.0F,
         front ? (clip.y / clip.w * 0.5F + 0.5F) * lowH : 0.0F,
         0.0F,
         front ? 1.0F : 0.0F
      );
   }

   private static float mod64(double value) {
      double m = value % 64.0;
      return (float)(m < 0.0 ? m + 64.0 : m);
   }

   public static void requestDiag() {
      if (Config.diag) {
         diagRequested = true;
      }
   }

   private static void packBegin() {
      PACK_SAVED[0] = GL33C.glGetInteger(35053);
      PACK_SAVED[1] = GL33C.glGetInteger(3330);
      PACK_SAVED[2] = GL33C.glGetInteger(3331);
      PACK_SAVED[3] = GL33C.glGetInteger(3332);
      PACK_SAVED[4] = GL33C.glGetInteger(3333);
      if (!loggedPack) {
         loggedPack = true;
         HolofoteClient.LOG
            .info(
               "[holofote] diag: estado de leitura do jogo antes de zerar: pbo {}, rowLength {}, skipRows {}, skipPixels {}, alignment {}",
               new Object[]{PACK_SAVED[0], PACK_SAVED[1], PACK_SAVED[2], PACK_SAVED[3], PACK_SAVED[4]}
            );
      }

      GL33C.glBindBuffer(35051, 0);
      GL33C.glPixelStorei(3330, 0);
      GL33C.glPixelStorei(3331, 0);
      GL33C.glPixelStorei(3332, 0);
      GL33C.glPixelStorei(3333, 1);
   }

   private static void packEnd() {
      GL33C.glPixelStorei(3330, PACK_SAVED[1]);
      GL33C.glPixelStorei(3331, PACK_SAVED[2]);
      GL33C.glPixelStorei(3332, PACK_SAVED[3]);
      GL33C.glPixelStorei(3333, PACK_SAVED[4]);
      GL33C.glBindBuffer(35051, PACK_SAVED[0]);
   }

   private static void diagnose(CameraRenderState var0, List<Lights.Light> var1, int var2, int var3, int var4, boolean var5, boolean var6, float var7) {
      try {
         Lights.Light var8 = (Lights.Light)var1.get(0);
         HolofoteClient.LOG
            .info(
               "[holofote] diag: camera {} {} {}, luz relativa {} {} {}, zeroToOne={}, invertida={}, rayZ={}",
               new Object[]{
                  f2(var0.pos.x),
                  f2(var0.pos.y),
                  f2(var0.pos.z),
                  f2(var8.x() - var0.pos.x),
                  f2(var8.y() - var0.pos.y),
                  f2(var8.z() - var0.pos.z),
                  var5,
                  var6,
                  f2(var7)
               }
            );
         if (diagFbo == 0) {
            diagFbo = GL33C.glGenFramebuffers();
         }

         GlStateManager._glBindFramebuffer(36008, diagFbo);
         GL33C.glFramebufferTexture2D(36008, 36096, 3553, var2, 0);
         GL33C.glReadBuffer(0);
         int var9 = GL33C.glCheckFramebufferStatus(36008);
         if (var9 != 36053) {
            GL33C.glFramebufferTexture2D(36008, 36096, 3553, 0, 0);
            GL33C.glFramebufferTexture2D(36008, 33306, 3553, var2, 0);
            var9 = GL33C.glCheckFramebufferStatus(36008);
         }

         StringBuilder var10 = new StringBuilder();
         if (var9 == 36053) {
            int[][] var11 = new int[][]{{var3 / 2, var4 / 2}, {var3 / 2, var4 / 6}, {var3 / 2, var4 * 5 / 6}, {var3 / 6, var4 / 2}, {var3 * 5 / 6, var4 / 2}};
            FloatBuffer var12 = BufferUtils.createFloatBuffer(1);

            for (int[] var16 : var11) {
               var12.clear();
               GL33C.glReadPixels(var16[0], var16[1], 1, 1, 6402, 5126, var12);
               var10.append(String.format("%.6f ", var12.get(0)));
            }
         } else {
            var10.append("fbo incompleto 0x").append(Integer.toHexString(var9));
         }

         GL33C.glFramebufferTexture2D(36008, 36096, 3553, 0, 0);
         GL33C.glFramebufferTexture2D(36008, 33306, 3553, 0, 0);
         HolofoteClient.LOG.info("[holofote] diag: profundidade (centro, cima, baixo, esq, dir) = {}", var10.toString().trim());
         GlStateManager._glBindFramebuffer(36008, lowFbo);
         GL33C.glReadBuffer(36064);
         FloatBuffer var18 = BufferUtils.createFloatBuffer(lowW * lowH * 4);
         GL33C.glReadPixels(0, 0, lowW, lowH, 6408, 5126, var18);
         float var19 = 0.0F;
         int var20 = 0;

         for (int var21 = 0; var21 < lowW * lowH; var21++) {
            float var22 = Math.max(var18.get(var21 * 4), Math.max(var18.get(var21 * 4 + 1), var18.get(var21 * 4 + 2)));
            if (var22 > 1.0E-4F) {
               var20++;
            }

            var19 = Math.max(var19, var22);
         }

         HolofoteClient.LOG
            .info("[holofote] diag: textura da luz {}x{}: {} pixels acesos, maximo {}", new Object[]{lowW, lowH, var20, String.format("%.3f", var19)});
      } catch (Throwable var17) {
         HolofoteClient.LOG.warn("[holofote] diag falhou: {}", var17.toString());
      }

      while (GL33C.glGetError() != 0) {
      }
   }

   private static float[] readColor(int var0, int var1, int var2) {
      Object var4;
      try {
         GlStateManager._glBindFramebuffer(36008, var0);
         GL33C.glReadBuffer(36064);
         ByteBuffer var3 = BufferUtils.createByteBuffer(4);
         GL33C.glReadPixels(var1, var2, 1, 1, 6408, 5121, var3);
         return new float[]{var3.get(0) & 255, var3.get(1) & 255, var3.get(2) & 255};
      } catch (Throwable var8) {
         var4 = null;
      } finally {
         while (GL33C.glGetError() != 0) {
         }
      }

      return (float[])var4;
   }

   private static String fmt(float[] var0) {
      return var0 == null ? "?" : String.format("(%d,%d,%d)", (int)var0[0], (int)var0[1], (int)var0[2]);
   }

   private static String f2(double var0) {
      return String.format(Locale.ROOT, "%.2f", var0);
   }

   static void mat(int var0, Matrix4f var1) {
      MAT.clear();
      var1.get(MAT);
      GL33C.glUniformMatrix4fv(var0, false, MAT);
   }

   static void bind2D(int var0, int var1) {
      GlStateManager._activeTexture(33984 + var0);
      GL33C.glBindSampler(var0, 0);
      GlStateManager._bindTexture(var1);
   }

   private static final class Saved {
      int program;
      int vao;
      int drawFbo;
      int readFbo;
      int activeTex;
      int unpackBuffer;
      int unpackAlign;
      int unpackRow;
      int unpackImgH;
      int unpackSkipRows;
      int unpackSkipPix;
      int unpackSkipImg;
      final int[] viewport = new int[4];
      final int[] tex2D = new int[4];
      final int[] tex3D = new int[4];
      final int[] sampler = new int[4];
      boolean blend;
      boolean depthTest;
      boolean cull;
      boolean scissor;
      boolean depthMask;
      int depthFunc;
      int srcRgb;
      int dstRgb;
      int srcA;
      int dstA;
      int eqRgb;
      int eqA;
      int colorMask;
      boolean saved;

      void save() {
         IntBuffer var1 = BeamRenderer.SAVE_INTS;
         var1.clear();
         this.program = GL33C.glGetInteger(35725);
         this.vao = GL33C.glGetInteger(34229);
         this.drawFbo = GL33C.glGetInteger(36006);
         this.readFbo = GL33C.glGetInteger(36010);
         this.activeTex = GL33C.glGetInteger(34016);
         this.unpackBuffer = GL33C.glGetInteger(35055);
         this.unpackAlign = GL33C.glGetInteger(3317);
         this.unpackRow = GL33C.glGetInteger(3314);
         this.unpackImgH = GL33C.glGetInteger(32878);
         this.unpackSkipRows = GL33C.glGetInteger(3315);
         this.unpackSkipPix = GL33C.glGetInteger(3316);
         this.unpackSkipImg = GL33C.glGetInteger(32877);
         GL33C.glGetIntegerv(2978, var1);

         for (int var2 = 0; var2 < 4; var2++) {
            this.viewport[var2] = var1.get(var2);
         }

         for (int var3 = 0; var3 < 4; var3++) {
            GL33C.glActiveTexture(33984 + var3);
            this.tex2D[var3] = GL33C.glGetInteger(32873);
            this.tex3D[var3] = GL33C.glGetInteger(32874);
            this.sampler[var3] = GL33C.glGetInteger(35097);
         }

         GL33C.glActiveTexture(this.activeTex);
         this.blend = GL33C.glIsEnabled(3042);
         this.depthTest = GL33C.glIsEnabled(2929);
         this.cull = GL33C.glIsEnabled(2884);
         this.scissor = GL33C.glIsEnabled(3089);
         this.depthMask = GL33C.glGetBoolean(2930);
         this.depthFunc = GL33C.glGetInteger(2932);
         this.srcRgb = GL33C.glGetInteger(32969);
         this.dstRgb = GL33C.glGetInteger(32968);
         this.srcA = GL33C.glGetInteger(32971);
         this.dstA = GL33C.glGetInteger(32970);
         this.eqRgb = GL33C.glGetInteger(32777);
         this.eqA = GL33C.glGetInteger(34877);
         ByteBuffer var4 = BeamRenderer.SAVE_BOOLS;
         var4.clear();
         GL33C.glGetBooleanv(3107, var4);
         this.colorMask = (var4.get(0) != 0 ? 1 : 0) | (var4.get(1) != 0 ? 2 : 0) | (var4.get(2) != 0 ? 4 : 0) | (var4.get(3) != 0 ? 8 : 0);
         this.saved = true;
      }

      void restore() {
         if (this.saved) {
            GL33C.glUseProgram(this.program);
            GL33C.glBindVertexArray(this.vao);
            GL33C.glBindBuffer(35052, this.unpackBuffer);
            GL33C.glPixelStorei(3317, this.unpackAlign);
            GL33C.glPixelStorei(3314, this.unpackRow);
            GL33C.glPixelStorei(32878, this.unpackImgH);
            GL33C.glPixelStorei(3315, this.unpackSkipRows);
            GL33C.glPixelStorei(3316, this.unpackSkipPix);
            GL33C.glPixelStorei(32877, this.unpackSkipImg);

            for (int var1 = 0; var1 < 4; var1++) {
               GlStateManager._activeTexture(33984 + var1);
               GL33C.glBindTexture(32879, this.tex3D[var1]);
               GlStateManager._bindTexture(this.tex2D[var1]);
               GL33C.glBindSampler(var1, this.sampler[var1]);
            }

            GlStateManager._activeTexture(this.activeTex);
            GlStateManager._glBindFramebuffer(36008, this.readFbo);
            GlStateManager._glBindFramebuffer(36009, this.drawFbo);
            GlStateManager._viewport(this.viewport[0], this.viewport[1], this.viewport[2], this.viewport[3]);
            if (this.blend) {
               GlStateManager._enableBlend(0);
            } else {
               GlStateManager._disableBlend(0);
            }

            GlStateManager._blendFuncSeparate(this.srcRgb, this.dstRgb, this.srcA, this.dstA);
            GlStateManager._blendEquationSeparate(this.eqRgb, this.eqA);
            if (this.depthTest) {
               GlStateManager._enableDepthTest();
            } else {
               GlStateManager._disableDepthTest();
            }

            GlStateManager._depthMask(this.depthMask);
            GlStateManager._depthFunc(this.depthFunc);
            if (this.cull) {
               GlStateManager._enableCull();
            } else {
               GlStateManager._disableCull();
            }

            if (this.scissor) {
               GlStateManager._enableScissorTest();
            } else {
               GlStateManager._disableScissorTest();
            }

            GlStateManager._colorMask(this.colorMask);
         }
      }
   }
}
