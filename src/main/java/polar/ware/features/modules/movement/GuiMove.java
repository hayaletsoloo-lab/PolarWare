package polar.ware.features.modules.movement;

import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import polar.ware.events.impl.PlayerUpdateEvent;
import polar.ware.features.modules.Module;
import polar.ware.setting.Setting;

public class GuiMove extends Module {
    public final Setting<Boolean> freeze = new Setting<>("FreezeOnClose", true);
    public final Setting<Integer> freezeTicks = new Setting<>("FreezeTicks", 10, 1, 20, v -> freeze.getValue());
    public final Setting<BypassMode> bypass = new Setting<>("Bypass", BypassMode.Grim);

    private boolean wasInScreen = false;
    private int currentFreeze = 0;

    public GuiMove() {
        super("GuiMove", Category.MOVEMENT);
    }

    @EventHandler
    public void onUpdate(PlayerUpdateEvent e) {
        if (fullNullCheck()) return;

        boolean inScreen = mc.currentScreen instanceof HandledScreen;

        if (wasInScreen && !inScreen) {
            if (freeze.getValue()) {
                currentFreeze = freezeTicks.getValue();
            }
        }
        wasInScreen = inScreen;

        if (currentFreeze > 0) {
            mc.player.setVelocity(0, 0, 0);
            currentFreeze--;
            
            if (bypass.getValue() == BypassMode.Grim) {
                sendPacket(new PlayerMoveC2SPacket.Full(mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getYaw(), mc.player.getPitch(), mc.player.isOnGround()));
            } else if (bypass.getValue() == BypassMode.Polar) {
                sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.isOnGround()));
            }
        }
    }

    public enum BypassMode {
        Grim, Polar, None
    }
}
