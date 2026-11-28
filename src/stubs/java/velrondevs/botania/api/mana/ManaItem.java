package velrondevs.botania.api.mana;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
/** Union of the old (1.20) and new (1.21) Botania ManaItem method names; compile-only stub. */
public interface ManaItem {
    int getMana();
    int getMaxMana();
    void addMana(int mana);
    boolean canReceiveManaFromPool(BlockEntity pool);
    boolean isNoExport();
    // 1.20-era names
    boolean canReceiveManaFromItem(ItemStack otherStack);
    boolean canExportManaToPool(BlockEntity pool);
    boolean canExportManaToItem(ItemStack otherStack);
    // 1.21 names
    boolean acceptDispatchedManaFromItem(ItemStack otherStack);
    boolean refuseRequestedManaFromItem(ItemStack otherStack);
    boolean canDrainManaToPool(BlockEntity pool);
    boolean canSendRequestedManaToItem(ItemStack otherStack);
}
