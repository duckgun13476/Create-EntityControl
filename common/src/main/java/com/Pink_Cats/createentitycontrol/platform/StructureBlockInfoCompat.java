package com.Pink_Cats.createentitycontrol.platform;

import com.pinkcats.torque.layer.TorqueLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public final class StructureBlockInfoCompat {
    private StructureBlockInfoCompat() {}

    public static BlockPos pos(StructureTemplate.StructureBlockInfo blockInfo) {
        return TorqueLayer.platform().world().structurePosition(blockInfo, BlockPos.class);
    }

    public static BlockState state(StructureTemplate.StructureBlockInfo blockInfo) {
        return TorqueLayer.platform().world().structureState(blockInfo, BlockState.class);
    }
}
