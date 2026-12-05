package polar.ware.features.modules.combat;

import meteordevelopment.orbit.EventHandler;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.Hand;
import polar.ware.events.impl.PlayerUpdateEvent;
import polar.ware.features.modules.Module;
import polar.ware.setting.Setting;

public class SilentPearl extends Module {
    public final Setting<Integer> delay = new Setting<>("Delay", 1, 1, 10);
    private int timer = 0;

    public SilentPearl() {
        super("SilentPearl", Category.COMBAT);
    }

    @EventHandler
    public void onUpdate(PlayerUpdateEvent e) {
        if (fullNullCheck() || mc.currentScreen != null) return;
        if (timer > 0) { timer--; return; }
        if (!mc.options.useKey.isPressed()) return;

        int pearlSlot = -1;
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getStack(i).getItem() == Items.ENDER_PEARL) {
                pearlSlot = i;
                break;
            }
        }
        if (pearlSlot == -1) return;

        int prevSlot = mc.player.getInventory().selectedSlot;
        sendPacket(new UpdateSelectedSlotC2SPacket(pearlSlot));
        sendSequencedPacket(id -> new PlayerInteractItemC2SPacket(Hand.MAIN_HAND, id, mc.player.getYaw(), mc.player.getPitch()));
        sendPacket(new UpdateSelectedSlotC2SPacket(prevSlot));
        
        mc.options.useKey.setPressed(false);
        timer = delay.getValue();
    }
}
