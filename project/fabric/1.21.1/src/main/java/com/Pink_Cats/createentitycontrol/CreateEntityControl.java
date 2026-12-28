package com.Pink_Cats.createentitycontrol;

import com.Pink_Cats.createentitycontrol.addition.OpacCompatBridge;
import com.Pink_Cats.createentitycontrol.command.BlockifyContraptionCommand;
import com.Pink_Cats.createentitycontrol.mixin.ControlledContraptionEntityAccessor;
import com.Pink_Cats.createentitycontrol.network.CreateEntityControlNetwork;
import com.mojang.logging.LogUtils;
import com.pinkcats.torque.layer.fabric.Torqueapi;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.ControlledContraptionEntity;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.contraptions.piston.LinearActuatorBlockEntity;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.slf4j.Logger;

public class CreateEntityControl implements ModInitializer {
    public static final String MODID = "createentitycontrol";
    public static final Logger LOGGER = LogUtils.getLogger();

    @Override
    public void onInitialize() {
        Torqueapi.ensureInitialized();
        Config.loadAtStartup();
        CreateEntityControlNetwork.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                BlockifyContraptionCommand.register(dispatcher, CreateEntityControl::disassemble));
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            // Report unavailable claim checks before players start moving contraptions.
            OpacCompatBridge.initialize();
            if (Config.debug) {
                LOGGER.info("Create Overwrite Success!");
            }
        });
        commonSetup();
    }

    private static void disassemble(AbstractContraptionEntity entity) {
        // Create Reforged clears the running state and restores the rope in the controller.
        if (entity instanceof ControlledContraptionEntity controlled) {
            BlockPos pos = ((ControlledContraptionEntityAccessor) controlled).createentitycontrol$getControllerPos();
            BlockEntity controller = pos == null ? null : controlled.level().getBlockEntity(pos);
            if (controller instanceof MechanicalBearingBlockEntity bearing && bearing.isAttachedTo(controlled)) {
                bearing.disassemble();
                return;
            }
            if (controller instanceof LinearActuatorBlockEntity actuator && actuator.isAttachedTo(controlled)) {
                actuator.disassemble();
                return;
            }
        }
        entity.disassemble();
    }

    private void commonSetup() {
        if (Config.debug) {
            LOGGER.info("Loading config");
            LOGGER.info("DEBUG IS ENABLED");
            LOGGER.info("squeeze limit count > {}", Config.squeeze_destroy_speed);
            LOGGER.info("mechanical bearing gear max speed > {}", Config.mechanical_bearing_gear_max_speed);
            LOGGER.info("block count limit > {}", Config.blocksLimitValues);
        }

        if (Config.debug_block_entity_problem) {
            LOGGER.info("DEBUG BLOCK_ENTITY_PROBLEM IS ENABLED");
        }
    }
}
