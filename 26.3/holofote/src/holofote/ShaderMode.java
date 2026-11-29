package holofote;

import java.lang.reflect.Method;
import net.fabricmc.loader.api.FabricLoader;

public final class ShaderMode {
   private static long frame;
   private static long checkedAt;
   private static boolean checkedOnce;
   private static boolean pack;
   private static boolean lastLogged;
   private static boolean loggedOnce;
   private static Object irisApi;
   private static Method isPackInUse;
   private static Method isShadowPass;
   private static boolean irisChecked;
   private static boolean irisPresent;

   private ShaderMode() {
   }

   public static void tickFrame() {
      frame++;
      if (!checkedOnce || frame - checkedAt >= 60L) {
         checkedOnce = true;
         checkedAt = frame;
         pack = irisPackInUse();
         if (!loggedOnce || pack != lastLogged) {
            loggedOnce = true;
            lastLogged = pack;
            if (pack) {
               HolofoteClient.LOG
                  .info(
                     Config.shader
                        ? "[holofote] shaderpack do Iris ligado: holofote vanilla desligado, holofote shader ligado (por cima da imagem do shaderpack)"
                        : "[holofote] shaderpack do Iris ligado e shader=0 na config: holofote desligado enquanto o shader estiver ativo"
                  );
            } else {
               HolofoteClient.LOG.info("[holofote] sem shaderpack: holofote vanilla ligado");
            }
         }
      }
   }

   public static boolean packActive() {
      return pack;
   }

   public static boolean vanillaOn() {
      return !pack;
   }

   public static boolean shaderOn() {
      return pack && Config.shader && !inShadowPass();
   }

   private static boolean loadIris() {
      if (irisChecked) {
         return irisPresent;
      } else {
         irisChecked = true;
         if (!FabricLoader.getInstance().isModLoaded("iris")) {
            irisPresent = false;
            return false;
         } else {
            try {
               Class var0 = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
               irisApi = var0.getMethod("getInstance").invoke(null);
               isPackInUse = var0.getMethod("isShaderPackInUse");

               try {
                  isShadowPass = var0.getMethod("isRenderingShadowPass");
               } catch (NoSuchMethodException var2) {
                  isShadowPass = null;
               }

               irisPresent = true;
            } catch (Throwable var3) {
               HolofoteClient.LOG.warn("[holofote] Iris instalado mas nao achei a API dele; holofote shader indisponivel: {}", var3.toString());
               irisPresent = false;
            }

            return irisPresent;
         }
      }
   }

   private static boolean irisPackInUse() {
      if (!loadIris()) {
         return false;
      } else {
         try {
            return (Boolean)isPackInUse.invoke(irisApi);
         } catch (Throwable var1) {
            return false;
         }
      }
   }

   private static boolean inShadowPass() {
      if (isShadowPass == null) {
         return false;
      } else {
         try {
            return (Boolean)isShadowPass.invoke(irisApi);
         } catch (Throwable var1) {
            return false;
         }
      }
   }
}
