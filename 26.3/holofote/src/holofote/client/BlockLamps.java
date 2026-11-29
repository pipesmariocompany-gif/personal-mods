package holofote.client;

import holofote.Lights;
import holofote.block.HolofoteBlockEntity;
import holofote.block.LampAnimation;
import holofote.block.LampSettings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientBlockEntityEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Os blocos holofote carregados no cliente, transformados em luzes pro desenho. */
public final class BlockLamps {
   private static final double MAX_DISTANCE = 192.0;
   private static final Set<HolofoteBlockEntity> LOADED = Collections.newSetFromMap(new IdentityHashMap<>());

   private BlockLamps() {
   }

   public static void init() {
      ClientBlockEntityEvents.BLOCK_ENTITY_LOAD.register((entity, level) -> {
         if (entity instanceof HolofoteBlockEntity lamp) {
            LOADED.add(lamp);
         }
      });
      ClientBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((entity, level) -> LOADED.remove(entity));
   }

   public static double gameTime(ClientLevel level) {
      return level.getGameTime() + (double)Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
   }

   public static float brightness(HolofoteBlockEntity lamp, double time) {
      if (!lamp.settings().on()) {
         return 0.0F;
      }
      return LampAnimation.brightness(time, lamp.litAt(), lamp.getBlockPos().asLong(), lamp.settings().blink());
   }

   /** Ate {@code limit} blocos ligados que mais importam pra camera (os que o alcance chega mais perto). */
   public static List<Lights.Light> nearest(Vec3 camera, int limit) {
      ClientLevel level = Minecraft.getInstance().level;
      List<Lights.Light> out = new ArrayList<>();
      if (level == null || camera == null || limit <= 0) {
         return out;
      }

      LOADED.removeIf(lamp -> lamp.isRemoved() || lamp.getLevel() != level);
      List<HolofoteBlockEntity> lit = new ArrayList<>();
      for (HolofoteBlockEntity lamp : LOADED) {
         if (lamp.settings().on() && Math.sqrt(distanceSqr(lamp, camera)) - lamp.settings().range() < MAX_DISTANCE) {
            lit.add(lamp);
         }
      }

      lit.sort(Comparator.comparingDouble(lamp -> Math.max(0.0, Math.sqrt(distanceSqr(lamp, camera)) - lamp.settings().range()) * 4.0
         + Math.sqrt(distanceSqr(lamp, camera))));
      double time = gameTime(level);

      // a luz piscando com brilho 0 continua na lista: senao as grades de sombra trocam de lugar a cada piscada
      // dos escolhidos, a ordem e fixa (pela posicao): a camera andando nao troca as grades de sombra de lugar
      List<HolofoteBlockEntity> chosen = new ArrayList<>(lit.subList(0, Math.min(limit, lit.size())));
      chosen.sort(Comparator.comparingLong(lamp -> lamp.getBlockPos().asLong()));
      for (int i = 0; i < chosen.size(); i++) {
         out.add(light(chosen.get(i), brightness(chosen.get(i), time)));
      }
      return out;
   }

   private static double distanceSqr(HolofoteBlockEntity lamp, Vec3 camera) {
      BlockPos p = lamp.getBlockPos();
      return camera.distanceToSqr(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5);
   }

   private static Lights.Light light(HolofoteBlockEntity lamp, float brightness) {
      LampSettings s = lamp.settings();
      BlockPos p = lamp.getBlockPos();
      double yaw = Math.toRadians(s.yaw());
      double pitch = Math.toRadians(s.pitch());
      return new Lights.Light(
         p.getX() + 0.5,
         p.getY() + 0.5,
         p.getZ() + 0.5,
         (float)(-Math.sin(yaw) * Math.cos(pitch)),
         (float)(-Math.sin(pitch)),
         (float)(Math.cos(yaw) * Math.cos(pitch)),
         s.angle(),
         s.range(),
         s.r(),
         s.g(),
         s.b(),
         s.intensity() * brightness,
         s.softness(),
         s.density(),
         s.scatter(),
         s.dust(),
         s.halo() * Math.min(1.0F, brightness),
         s.style()
      );
   }
}
