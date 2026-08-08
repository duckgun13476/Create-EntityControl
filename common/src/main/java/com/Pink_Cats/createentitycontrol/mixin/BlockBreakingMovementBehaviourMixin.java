package com.Pink_Cats.createentitycontrol.mixin;

import com.Pink_Cats.createentitycontrol.addition.ContraptionClusterController;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.ControlledContraptionEntity;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.pulley.PulleyBlockEntity;
import com.simibubi.create.content.kinetics.base.BlockBreakingMovementBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BlockBreakingMovementBehaviour.class, remap = false)
public abstract class BlockBreakingMovementBehaviourMixin {

    private static final float OVER_LIMIT_PULLEY_BREAK_SPEED_MULTIPLIER = 0.1F;

    @Inject(method = "getBlockBreakingSpeed", at = @At("RETURN"), cancellable = true)
    private void createentitycontrol$slowOverLimitPulleyBreaker(
            MovementContext context,
            CallbackInfoReturnable<Float> cir
    ) {
        if (!isOverLimitPulleyContraption(context)) {
            return;
        }

        cir.setReturnValue(cir.getReturnValueF() * OVER_LIMIT_PULLEY_BREAK_SPEED_MULTIPLIER);
    }

    private static boolean isOverLimitPulleyContraption(MovementContext context) {
        if (context == null || context.contraption == null) {
            return false;
        }

        AbstractContraptionEntity entity = context.contraption.entity;
        if (!(entity instanceof ControlledContraptionEntity controlledEntity)
                || !ContraptionClusterController.isOverLimit(entity)) {
            return false;
        }

        BlockPos controllerPos = ((ControlledContraptionEntityAccessor) controlledEntity)
                .createentitycontrol$getControllerPos();
        if (controllerPos == null) {
            return false;
        }

        BlockEntity blockEntity = context.world.getBlockEntity(controllerPos);
        return blockEntity instanceof PulleyBlockEntity;
    }
}
