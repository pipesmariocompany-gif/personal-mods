package holofote.block;

import holofote.HolofoteMod;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Bloco invisivel e sem colisao, como o bloco de luz do jogo: depois de colocado nao aparece nada. So com o item
 * Holofote na mao os pontos no meio das faces e a caixa de selecao voltam, pra achar, configurar e quebrar.
 */
public class HolofoteBlock extends BaseEntityBlock {
   /** Quem abre a tela e o cliente (registrado em HolofoteClient); o servidor nunca carrega classes de tela. */
   public static Consumer<BlockPos> screenOpener = pos -> {};

   public HolofoteBlock(Properties properties) {
      super(properties);
   }

   @Override
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new HolofoteBlockEntity(pos, state);
   }

   @Override
   protected RenderShape getRenderShape(BlockState state) {
      return RenderShape.INVISIBLE;
   }

   /** Sem o item na mao a mira atravessa o bloco: nem contorno aparece. */
   @Override
   protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return context.isHoldingItem(HolofoteMod.ITEM) ? Shapes.block() : Shapes.empty();
   }

   @Override
   protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
      return 1.0F;
   }

   @Override
   protected boolean propagatesSkylightDown(BlockState state) {
      return true;
   }

   @Override
   public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
      super.setPlacedBy(level, pos, state, placer, stack);
      if (!level.isClientSide() && level.getBlockEntity(pos) instanceof HolofoteBlockEntity lamp) {
         float yaw = placer == null ? 0.0F : wrap(placer.getYRot());
         float pitch = placer == null ? 45.0F : placer.getXRot();
         lamp.placed(yaw, pitch);
      }
   }

   private static float wrap(float degrees) {
      float v = degrees % 360.0F;
      return v >= 180.0F ? v - 360.0F : (v < -180.0F ? v + 360.0F : v);
   }

   @Override
   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
      if (!player.mayBuild()) {
         return InteractionResult.PASS;
      }
      if (level.isClientSide()) {
         screenOpener.accept(pos.immutable());
      }
      return InteractionResult.SUCCESS;
   }
}
