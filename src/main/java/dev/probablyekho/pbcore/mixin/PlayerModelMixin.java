package dev.probablyekho.pbcore.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin<T extends LivingEntity> {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void pointForward(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if(entity == player) {
            if(minecraft.options.keyUse.isDown() && player.getMainHandItem().isEmpty()) {
                PlayerModel<?> model = (PlayerModel<?>)(Object)this;
                ModelPart arm = entity.getMainArm() == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
                ModelPart armOff = entity.getMainArm() == HumanoidArm.LEFT ? model.rightArm : model.leftArm;
                ModelPart sleeve = entity.getMainArm() == HumanoidArm.RIGHT ? model.rightSleeve : model.leftSleeve;
                ModelPart sleeveOff = entity.getMainArm() == HumanoidArm.LEFT ? model.rightSleeve : model.leftSleeve;
                arm.xRot = model.head.xRot - Mth.HALF_PI;
                sleeve.xRot = model.head.xRot - Mth.HALF_PI;
                arm.yRot = model.head.yRot;
                sleeve.yRot = model.head.yRot;
                if(player.isCrouching()) {
                    armOff.xRot = arm.xRot;
                    sleeveOff.xRot = sleeve.xRot;
                    armOff.yRot = arm.yRot;
                    sleeveOff.yRot = sleeve.yRot;
                }
            }
        }
    }
}
