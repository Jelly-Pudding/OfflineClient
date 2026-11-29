package com.jellypudding.offlineclient.mixin;

import com.jellypudding.offlineclient.OfflineClient;
import com.jellypudding.offlineclient.event.events.ClientTickEvent;
import com.jellypudding.offlineclient.event.events.LeftClickEvent;
import com.jellypudding.offlineclient.event.events.RightClickEvent;
import com.jellypudding.offlineclient.modules.player.FrameInput;
import com.jellypudding.offlineclient.modules.player.Ghost;
import com.jellypudding.offlineclient.modules.player.Multitask;
import com.jellypudding.offlineclient.modules.player.NoInteract;
import com.jellypudding.offlineclient.modules.render.ClearView;
import com.jellypudding.offlineclient.modules.render.Esp;
import com.jellypudding.offlineclient.modules.render.Freecam;
import com.jellypudding.offlineclient.util.AttackTimer;
import com.jellypudding.offlineclient.util.BlockMiner;
import com.jellypudding.offlineclient.util.BlockUtil;
import com.jellypudding.offlineclient.util.Feeding;
import com.jellypudding.offlineclient.util.InputUtil;
import com.jellypudding.offlineclient.util.Modules;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

    @Shadow
    private void handleKeybinds() {
    }

    @Shadow
    private void continueAttack(boolean holding) {
    }

    // Whether the attack key was down at the last frame's key read. Every tick until the next frame mines with it.
    @Unique
    private boolean offlineclient$breaking;

    // True whilst a right click runs with its crosshair target blanked.
    @Unique
    private boolean offlineclient$blank;

    @Unique
    private static boolean offlineclient$frameInput() {
        return Modules.enabled(FrameInput.class);
    }

    // Whilst FrameInput reads the keys once a frame the tick skips its own read.
    @WrapOperation(method = "tick()V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;handleKeybinds()V"))
    private void tickKeybinds(Minecraft instance, Operation<Void> original) {
        if (offlineclient$frameInput()) {
            continueAttack(offlineclient$breaking);
            return;
        }
        original.call(instance);
    }

    // Mining still runs once a tick even whilst the keys are read every frame.
    @WrapOperation(method = "handleKeybinds()V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;continueAttack(Z)V"))
    private void frameAttack(Minecraft instance, boolean holding, Operation<Void> original) {
        if (offlineclient$frameInput()) {
            offlineclient$breaking = holding;
            return;
        }
        original.call(instance, holding);
    }

    // Like the tick this reads the keys only whilst no screen or overlay is up.
    @Inject(method = "renderFrame(Z)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;endFrame()V",
            shift = At.Shift.AFTER))
    private void onRenderFrame(boolean advanceTime, CallbackInfo ci) {
        Minecraft mc = OfflineClient.MC;
        if (mc.player != null && mc.gui.screen() == null && mc.gui.overlay() == null
            && offlineclient$frameInput()) {
            handleKeybinds();
        }
    }

    @Inject(method = "tick()V", at = @At("TAIL"))
    private void onTick(CallbackInfo ci) {
        OfflineClient.INSTANCE.getEventBus().post(ClientTickEvent.INSTANCE);
    }

    // Vanilla aborts any block mining every tick the attack key is up and
    // restarts it on whatever the crosshair hits. NoInteract only hears about a block the held
    // key would mine. A kept block lets go of the one being mined as any other block would.
    @Inject(method = "continueAttack(Z)V", at = @At("HEAD"), cancellable = true)
    private void onContinueAttack(boolean holding, CallbackInfo ci) {
        if (BlockMiner.isActive() || offlineclient$clicksBlocked()) {
            ci.cancel();
            return;
        }
        NoInteract noInteract = Modules.active(NoInteract.class);
        BlockHitResult aimed = BlockUtil.aimedBlock();
        if (holding && noInteract != null && aimed != null && noInteract.blocksMining(aimed.getBlockPos())) {
            OfflineClient.MC.gameMode.stopDestroyBlock();
            ci.cancel();
        }
    }

    // The punch that follows every tick of mining by hand. It stays here whilst a module waits
    // for the attack cooldown the punch would start again.
    @WrapOperation(method = "continueAttack(Z)V", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private void miningPunch(ClientPacketListener connection, Packet<?> punch, Operation<Void> original) {
        if (AttackTimer.letsMiningPunch()) {
            original.call(connection, punch);
        }
    }

    @Inject(method = "startAttack()Z", at = @At("HEAD"), cancellable = true)
    private void onStartAttack(CallbackInfoReturnable<Boolean> cir) {
        if (OfflineClient.INSTANCE.getEventBus().post(new LeftClickEvent()).isCancelled()
            || offlineclient$clicksBlocked()) {
            cir.setReturnValue(false);
            return;
        }
        NoInteract noInteract = Modules.active(NoInteract.class);
        HitResult target = OfflineClient.MC.hitResult;
        if (noInteract != null && target != null && noInteract.blocksAttack(target)) {
            cir.setReturnValue(false);
        }
    }

    // Freecam can hold the clicks back and a ghost's clicks never reach the world.
    @Unique
    private static boolean offlineclient$clicksBlocked() {
        Freecam freecam = Modules.get(Freecam.class);
        if (freecam != null && freecam.blocksClicks()) {
            return true;
        }
        Ghost ghost = Modules.get(Ghost.class);
        return ghost != null && ghost.walking();
    }

    // Blanks the crosshair target whilst a feeder holds the use key. A chest
    // or villager then cannot swallow the bite. Restored after. NoInteract blanks
    // it the same way to use the held item past a block or entity it protects.
    @WrapMethod(method = "startUseItem()V")
    private void wrapStartUseItem(Operation<Void> original) {
        Minecraft mc = OfflineClient.MC;
        HitResult real = mc.hitResult;
        if (real == null || real.getType() == HitResult.Type.MISS
            || !(Feeding.busy(null) || offlineclient$clicksAsAir(real))) {
            original.call();
            return;
        }
        mc.hitResult = BlockHitResult.miss(real.getLocation(), Direction.UP,
            BlockPos.containing(real.getLocation()));
        offlineclient$blank = true;
        try {
            original.call();
        } finally {
            offlineclient$blank = false;
            mc.hitResult = real;
        }
    }

    @Unique
    private static boolean offlineclient$clicksAsAir(HitResult target) {
        NoInteract noInteract = Modules.active(NoInteract.class);
        return noInteract != null && noInteract.clicksAsAir(target);
    }

    @Inject(method = "startUseItem()V", at = @At("HEAD"), cancellable = true)
    private void onStartUseItem(CallbackInfo ci) {
        boolean byModule = InputUtil.usesForItself();
        if (OfflineClient.INSTANCE.getEventBus().post(new RightClickEvent(offlineclient$blank, byModule))
            .isCancelled()) {
            ci.cancel();
        }
    }

    // The one place the game asks whether to leave part of the debug screen out.
    @Inject(method = "showOnlyReducedInfo()Z", at = @At("HEAD"), cancellable = true)
    private void onShowOnlyReducedInfo(CallbackInfoReturnable<Boolean> cir) {
        ClearView clearView = Modules.active(ClearView.class);
        if (clearView != null && clearView.blocksReducedDebug()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "shouldEntityAppearGlowing(Lnet/minecraft/world/entity/Entity;)Z",
        at = @At("HEAD"),
        cancellable = true)
    private void onShouldEntityAppearGlowing(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        Esp esp = Modules.get(Esp.class);
        if (esp != null && esp.shouldGlow(entity)) {
            cir.setReturnValue(true);
        }
    }

    // Vanilla swallows a right click for as long as a block is being broken.
    @ModifyExpressionValue(method = "startUseItem()V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;isDestroying()Z"))
    private boolean allowUseWhileMining(boolean original) {
        Multitask multitask = offlineclient$module();
        return original && (multitask == null || !multitask.usesWhileMining());
    }

    // Vanilla stops block breaking for as long as an item is in use.
    @ModifyExpressionValue(method = "continueAttack(Z)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"))
    private boolean allowMineWhileUsing(boolean original) {
        Multitask multitask = offlineclient$module();
        return original && (multitask == null || !multitask.minesWhileUsing());
    }

    // Vanilla takes a whole branch whilst an item is in use where clicks
    // are drained instead of acted on. That branch also releases the item.
    @WrapOperation(method = "handleKeybinds()V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z", ordinal = 0))
    private boolean allowAttackWhileUsing(LocalPlayer player, Operation<Boolean> original) {
        boolean using = original.call(player);
        Multitask multitask = offlineclient$module();
        if (!using || multitask == null || !multitask.attacksWhileUsing()) {
            return using;
        }
        Minecraft mc = OfflineClient.MC;
        if (!mc.options.keyUse.isDown()) {
            mc.gameMode.releaseUsingItem(player);
        }
        while (mc.options.keyUse.consumeClick()) {
            // A queued right click would restart the use this tick.
        }
        return false;
    }

    @Unique
    private static Multitask offlineclient$module() {
        return Modules.get(Multitask.class);
    }
}
