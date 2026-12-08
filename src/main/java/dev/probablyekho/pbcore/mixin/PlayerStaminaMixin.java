package dev.probablyekho.pbcore.mixin;

import com.evandev.modest_meals.stamina.PlayerStamina;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerStamina.class)
public class PlayerStaminaMixin {
    @Inject(method = "regainRate", at = @At("HEAD"), cancellable = true)
    private void noStaminaRegain(CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(0F);
    }
    @Inject(method = "rechargeRate", at = @At("HEAD"), cancellable = true)
    private void noStaminaRecharge(CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(0F);
    }
}
