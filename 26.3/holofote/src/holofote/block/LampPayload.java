package holofote.block;

import holofote.HolofoteMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Cliente -> servidor: ajustes novos de um bloco holofote. */
public record LampPayload(BlockPos pos, LampSettings settings) implements CustomPacketPayload {
   public static final CustomPacketPayload.Type<LampPayload> TYPE = new CustomPacketPayload.Type<>(HolofoteMod.id("ajustes"));

   public static final StreamCodec<RegistryFriendlyByteBuf, LampPayload> CODEC = StreamCodec.of(
      (buf, payload) -> {
         buf.writeBlockPos(payload.pos);
         payload.settings.write(buf);
      },
      buf -> new LampPayload(buf.readBlockPos(), LampSettings.read(buf))
   );

   @Override
   public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
