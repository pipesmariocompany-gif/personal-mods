package holofote.block;

import net.minecraft.network.FriendlyByteBuf;

/** Tudo que da pra configurar num bloco holofote. yaw/pitch em graus, na convencao do Minecraft. */
public record LampSettings(
   boolean on,
   int style,
   float yaw,
   float pitch,
   float angle,
   float range,
   float intensity,
   float r,
   float g,
   float b,
   float softness,
   float density,
   float scatter,
   float dust,
   float halo,
   boolean blink
) {
   public static final int CINEMA = 0;
   public static final int PSX = 1;

   public static final LampSettings DEFAULT = new LampSettings(
      true, CINEMA, 0.0F, 45.0F, 18.0F, 32.0F, 1.2F, 1.0F, 0.91F, 0.75F, 0.35F, 0.6F, 0.45F, 0.45F, 1.0F, true
   );

   /** Valores dentro dos limites (o pacote vem do cliente: nunca confiar). */
   public LampSettings clamped() {
      return new LampSettings(
         on,
         style == PSX ? PSX : CINEMA,
         fix(yaw, -180.0F, 180.0F, 0.0F),
         fix(pitch, -90.0F, 90.0F, 45.0F),
         fix(angle, 2.0F, 60.0F, 18.0F),
         fix(range, 4.0F, 96.0F, 32.0F),
         fix(intensity, 0.0F, 4.0F, 1.2F),
         fix(r, 0.0F, 1.0F, 1.0F),
         fix(g, 0.0F, 1.0F, 1.0F),
         fix(b, 0.0F, 1.0F, 1.0F),
         fix(softness, 0.0F, 1.0F, 0.35F),
         fix(density, 0.0F, 2.0F, 0.6F),
         fix(scatter, 0.0F, 0.9F, 0.45F),
         fix(dust, 0.0F, 1.0F, 0.45F),
         fix(halo, 0.0F, 3.0F, 1.0F),
         blink
      );
   }

   private static float fix(float v, float min, float max, float fallback) {
      return Float.isFinite(v) ? Math.max(min, Math.min(max, v)) : fallback;
   }

   public LampSettings withAim(float newYaw, float newPitch) {
      return new LampSettings(on, style, newYaw, newPitch, angle, range, intensity, r, g, b, softness, density, scatter, dust, halo, blink);
   }

   void write(FriendlyByteBuf buf) {
      buf.writeBoolean(on);
      buf.writeByte(style);
      for (float v : new float[]{yaw, pitch, angle, range, intensity, r, g, b, softness, density, scatter, dust, halo}) {
         buf.writeFloat(v);
      }
      buf.writeBoolean(blink);
   }

   static LampSettings read(FriendlyByteBuf buf) {
      boolean on = buf.readBoolean();
      int style = buf.readByte();
      float[] v = new float[13];
      for (int i = 0; i < v.length; i++) {
         v[i] = buf.readFloat();
      }
      return new LampSettings(on, style, v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], v[9], v[10], v[11], v[12], buf.readBoolean());
   }
}
