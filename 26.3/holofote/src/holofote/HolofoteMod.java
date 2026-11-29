package holofote;

import holofote.block.HolofoteBlock;
import holofote.block.HolofoteBlockEntity;
import holofote.block.LampPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Parte comum (cliente e servidor): o bloco holofote, o item e o pacote de ajustes. */
public class HolofoteMod implements ModInitializer {
   public static HolofoteBlock BLOCK;
   public static Item ITEM;
   public static BlockEntityType<HolofoteBlockEntity> BLOCK_ENTITY;

   public static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("holofote", path);
   }

   @Override
   public void onInitialize() {
      ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id("holofote"));
      BLOCK = Registry.register(
         BuiltInRegistries.BLOCK,
         blockKey,
         new HolofoteBlock(BlockBehaviour.Properties.of().setId(blockKey).noOcclusion().noCollision().strength(0.3F).sound(SoundType.GLASS))
      );
      ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id("holofote"));
      ITEM = Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(BLOCK, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
      BLOCK_ENTITY = Registry.register(
         BuiltInRegistries.BLOCK_ENTITY_TYPE, id("holofote"), FabricBlockEntityTypeBuilder.create(HolofoteBlockEntity::new, BLOCK).build()
      );
      CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("functional_blocks")))
         .register(output -> output.accept(ITEM));

      PayloadTypeRegistry.serverboundPlay().register(LampPayload.TYPE, LampPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(LampPayload.TYPE, (payload, context) -> apply(context.player(), payload));
   }

   /** So aceita ajuste de quem esta perto do bloco e pode construir. */
   private static void apply(ServerPlayer player, LampPayload payload) {
      BlockPos pos = payload.pos();
      if (player.mayBuild()
         && player.level().isLoaded(pos)
         && player.isWithinBlockInteractionRange(pos, 8.0)
         && player.level().mayInteract(player, pos)
         && player.level().getBlockEntity(pos) instanceof HolofoteBlockEntity lamp) {
         lamp.apply(payload.settings());
      }
   }
}
