package dev.doolemc.craftbook.lectern;

import dev.doolemc.craftbook.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.voxelyn.api.ModContext;
import net.voxelyn.api.block.BlockExtension;
import net.voxelyn.api.event.ContentFrozenEvent;

/**
 * A lectern only knows the game's own two books by their contents, so it is told about ours. It keeps the type of the
 * game's lectern and is saved like one, so a world stays as it is when the mod is taken out.
 */
public final class BookLectern extends LecternBlockEntity {
    private BookLectern(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    /** Puts this in the place of the game's own on every lectern. */
    public static void register(ModContext context) {
        // For a lectern that is placed.
        context.blockBehaviours().extend(() -> Blocks.LECTERN, new BlockExtension() {
            @Override
            public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
                return new BookLectern(pos, state);
            }
        });
        // For one from a saved world, which the game makes by its type without asking the block.
        context.events().listen(ContentFrozenEvent.class, event -> BlockEntityTypes.LECTERN.factory = BookLectern::new);
    }

    @Override
    public boolean hasBook() {
        return super.hasBook() || getBook().is(ModContent.book());
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        AbstractContainerMenu menu = super.createMenu(containerId, inventory, player);
        // The game keeps the container of a lectern to itself, but the slot of its menu shows it.
        return getBook().is(ModContent.book()) ? new LecternBookMenu(containerId, menu.getSlot(0).container) : menu;
    }
}
