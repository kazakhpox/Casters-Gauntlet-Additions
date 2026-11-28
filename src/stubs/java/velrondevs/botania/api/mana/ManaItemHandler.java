package velrondevs.botania.api.mana;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
public interface ManaItemHandler {
    static ManaItemHandler instance() { throw new AssertionError(); }
    default int requestMana(ItemStack stack, Player player, int manaToGet, boolean remove) { throw new AssertionError(); }
}
