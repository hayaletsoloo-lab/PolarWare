package polar.ware.features.modules.combat;

import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.math.Vec3d;
import polar.ware.core.manager.client.ModuleManager;
import polar.ware.events.impl.PacketEvent;
import polar.ware.events.impl.PlayerUpdateEvent;
import polar.ware.features.modules.Module;
import polar.ware.setting.Setting;

public class Reach extends Module {
    public final Setting<Float> blocksRange = new Setting<>("BlocksRange", 4.5f, 0.1f, 10.0f);
    public final Setting<Float> entityRange = new Setting<>("EntityRange", 3.35f, 3.0f, 3.5f);
    public final Setting<Boolean> creative = new Setting<>("Creative", false);
    public final Setting<Float> creativeBlocksRange = new Setting<>("CBlocksRange", 5f, 0.1f, 10.0f, v -> creative.getValue());
    public final Setting<Float> creativeEntityRange = new Setting<>("CEntityRange", 5f, 0.1f, 10.0f, v -> creative.getValue());
    public final Setting<Mode> mode = new Setting<>("Mode", Mode.Grim);

    public Reach() {
        super("Reach", Category.COMBAT);
    }

    @Override
    public void onEnable() {
        if (fullNullCheck()) return;
        updateAttribute();
    }

    @Override
    public void onDisable() {
        if (fullNullCheck()) return;
        if (mc.player.getAttributeInstance(EntityAttributes.PLAYER_ENTITY_INTERACTION_RANGE) != null) {
            mc.player.getAttributeInstance(EntityAttributes.PLAYER_ENTITY_INTERACTION_RANGE).setBaseValue(3.0f);
        }
        if (mc.player.getAttributeInstance(EntityAttributes.PLAYER_BLOCK_INTERACTION_RANGE) != null) {
            mc.player.getAttributeInstance(EntityAttributes.PLAYER_BLOCK_INTERACTION_RANGE).setBaseValue(4.5f);
        }
    }

    @EventHandler
    public void onUpdate(PlayerUpdateEvent e) {
        if (fullNullCheck()) return;
        updateAttribute();
    }

    private void updateAttribute() {
        float eRange = creative.getValue() ? creativeEntityRange.getValue() : entityRange.getValue();
        float bRange = creative.getValue() ? creativeBlocksRange.getValue() : blocksRange.getValue();

        if (mc.player.getAttributeInstance(EntityAttributes.PLAYER_ENTITY_INTERACTION_RANGE) != null) {
            mc.player.getAttributeInstance(EntityAttributes.PLAYER_ENTITY_INTERACTION_RANGE).setBaseValue(eRange);
        }
        if (mc.player.getAttributeInstance(EntityAttributes.PLAYER_BLOCK_INTERACTION_RANGE) != null) {
            mc.player.getAttributeInstance(EntityAttributes.PLAYER_BLOCK_INTERACTION_RANGE).setBaseValue(bRange);
        }
    }

    @EventHandler
    public void onPacketSend(PacketEvent.Send e) {
        if (fullNullCheck()) return;
        if (!(e.getPacket() instanceof PlayerInteractEntityC2SPacket)) return;
        if (ModuleManager.aura.target == null) return;

        double dist = mc.player.distanceTo(ModuleManager.aura.target);
        if (dist <= 3.0) return;

        switch (mode.getValue()) {
            case Grim -> {
                Vec3d targetVec = ModuleManager.aura.target.getPos();
                Vec3d playerVec = mc.player.getPos();
                Vec3d diff = targetVec.subtract(playerVec).normalize().multiply(0.12);
                
                sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(playerVec.x + diff.x, playerVec.y, playerVec.z + diff.z, mc.player.isOnGround()));
                sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(playerVec.x, playerVec.y, playerVec.z, mc.player.isOnGround()));
            }
            case Polar -> {
                Vec3d targetVec = ModuleManager.aura.target.getPos();
                Vec3d playerVec = mc.player.getPos();
                Vec3d diff = targetVec.subtract(playerVec).normalize().multiply(0.08);
                
                sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(playerVec.x + diff.x, playerVec.y + 0.01, playerVec.z + diff.z, false));
                sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(playerVec.x, playerVec.y, playerVec.z, mc.player.isOnGround()));
            }
            case Vulcan -> {
                sendPacket(new PlayerMoveC2SPacket.Full(mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getYaw(), mc.player.getPitch(), mc.player.isOnGround()));
            }
            case Intave -> {
                Vec3d targetVec = ModuleManager.aura.target.getPos();
                Vec3d playerVec = mc.player.getPos();
                Vec3d diff = targetVec.subtract(playerVec).normalize().multiply(0.15);
                
                sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(playerVec.x + diff.x, playerVec.y, playerVec.z + diff.z, false));
                sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(playerVec.x, playerVec.y, playerVec.z, true));
            }
            case MLSAC -> {
                if (Math.random() > 0.4) {
                    Vec3d targetVec = ModuleManager.aura.target.getPos();
                    Vec3d playerVec = mc.player.getPos();
                    Vec3d diff = targetVec.subtract(playerVec).normalize().multiply(0.06);
                    
                    sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(playerVec.x + diff.x, playerVec.y, playerVec.z + diff.z, false));
                    sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(playerVec.x, playerVec.y, playerVec.z, mc.player.isOnGround()));
                }
            }
        }
    }

    @Override
    public String getDisplayInfo() {
        return "B: " + blocksRange.getValue() + " E:" + entityRange.getValue();
    }

    public enum Mode {
        Vanilla, Grim, Polar, Intave, Vulcan, MLSAC
    }
}
