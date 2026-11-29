package holofote.block;

import holofote.HolofoteMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Guarda os ajustes do bloco e o tick em que ele acendeu; vai pro cliente pelo pacote normal de bloco. */
public class HolofoteBlockEntity extends BlockEntity {
   private LampSettings settings = LampSettings.DEFAULT;
   private long litAt = Long.MIN_VALUE / 4L;

   public HolofoteBlockEntity(BlockPos pos, BlockState state) {
      super(HolofoteMod.BLOCK_ENTITY, pos, state);
   }

   public LampSettings settings() {
      return settings;
   }

   public long litAt() {
      return litAt;
   }

   /** No servidor: troca os ajustes. Se estava apagado e acendeu, a animacao comeca agora. */
   public void apply(LampSettings next) {
      LampSettings clean = next.clamped();
      if (clean.on() && !settings.on() && level != null) {
         litAt = level.getGameTime();
      }
      settings = clean;
      sync();
   }

   /** Bloco recem colocado: aponta pra onde o jogador olhava e acende. */
   public void placed(float yaw, float pitch) {
      settings = settings.withAim(yaw, pitch).clamped();
      if (level != null) {
         litAt = level.getGameTime();
      }
      sync();
   }

   private void sync() {
      setChanged();
      if (level != null && !level.isClientSide()) {
         level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
      }
   }

   @Override
   protected void saveAdditional(ValueOutput out) {
      super.saveAdditional(out);
      out.putBoolean("ligado", settings.on());
      out.putInt("estilo", settings.style());
      out.putFloat("yaw", settings.yaw());
      out.putFloat("pitch", settings.pitch());
      out.putFloat("abertura", settings.angle());
      out.putFloat("alcance", settings.range());
      out.putFloat("intensidade", settings.intensity());
      out.putFloat("r", settings.r());
      out.putFloat("g", settings.g());
      out.putFloat("b", settings.b());
      out.putFloat("suavidade", settings.softness());
      out.putFloat("densidade", settings.density());
      out.putFloat("dispersao", settings.scatter());
      out.putFloat("poeira", settings.dust());
      out.putFloat("halo", settings.halo());
      out.putBoolean("piscar", settings.blink());
      out.putLong("acendeuEm", litAt);
   }

   @Override
   protected void loadAdditional(ValueInput in) {
      super.loadAdditional(in);
      LampSettings d = LampSettings.DEFAULT;
      settings = new LampSettings(
         in.getBooleanOr("ligado", d.on()),
         in.getIntOr("estilo", d.style()),
         in.getFloatOr("yaw", d.yaw()),
         in.getFloatOr("pitch", d.pitch()),
         in.getFloatOr("abertura", d.angle()),
         in.getFloatOr("alcance", d.range()),
         in.getFloatOr("intensidade", d.intensity()),
         in.getFloatOr("r", d.r()),
         in.getFloatOr("g", d.g()),
         in.getFloatOr("b", d.b()),
         in.getFloatOr("suavidade", d.softness()),
         in.getFloatOr("densidade", d.density()),
         in.getFloatOr("dispersao", d.scatter()),
         in.getFloatOr("poeira", d.dust()),
         in.getFloatOr("halo", d.halo()),
         in.getBooleanOr("piscar", d.blink())
      ).clamped();
      litAt = in.getLongOr("acendeuEm", Long.MIN_VALUE / 4L);
   }

   @Override
   public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
      return saveCustomOnly(registries);
   }

   @Override
   public Packet<ClientGamePacketListener> getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }
}
