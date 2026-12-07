package polar.ware.injection;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import polar.ware.core.manager.client.ModuleManager;

@Mixin(net.minecraft.client.network.ClientPlayerInteractionManager.class)
public class MixinAttack {

    @Inject(method = "attackEntity", at = @At("HEAD"), cancellable = true)
    private void onAttackEntity(PlayerEntity player, Entity target, CallbackInfo ci) {
        if (ModuleManager.aura == null || !ModuleManager.aura.isEnabled()) return;
        if (ModuleManager.aura.target == null || ModuleManager.aura.target != target) return;

        // Kalkan Kırma (Shield Breaker)
        if (ModuleManager.aura.shieldBreaker.getValue() && target instanceof PlayerEntity targetPlayer) {
            if (targetPlayer.isUsingItem() && (targetPlayer.getOffHandStack().getItem() == Items.SHIELD || targetPlayer.getMainHandStack().getItem() == Items.SHIELD)) {
                int axeSlot = findAxeSlot(player);
                if (axeSlot != -1) {
                    int currentSlot = player.getInventory().selectedSlot;
                    
                    // Kalkanı kırmak için axe'e geç (Sunucuya paket gönder)
                    player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(axeSlot));
                    
                    // Vuruşu gerçekleştir (Mace veya Axe ile)
                    player.networkHandler.sendPacket(new net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket(target, player.isSneaking(), Hand.MAIN_HAND));
                    player.swingHand(Hand.MAIN_HAND);
                    
                    // Eski slota geri dön
                    player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(currentSlot));
                    
                    ci.cancel();
                    return;
                }
            }
        }

        // Zıplamadan Crit Atma (Packet Criticals)
        if (ModuleManager.aura.smartCrit.getValue().isEnabled() && player.isOnGround()) {
            double x = player.getX();
            double y = player.getY();
            double z = player.getZ();

            // Sahte yukarı ve aşağı hareket paketleri (Grim/Polar için fall distance hilesi)
            player.networkHandler.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(x, y + 0.0625, z, false));
            player.networkHandler.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(x, y + 0.0625, z, true));
            player.networkHandler.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(x, y, z, false));
        }
    }

    private int findAxeSlot(PlayerEntity player) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty() && stack.getItem() instanceof AxeItem) {
                return i;
            }
        }
        return -1;
    }
}
