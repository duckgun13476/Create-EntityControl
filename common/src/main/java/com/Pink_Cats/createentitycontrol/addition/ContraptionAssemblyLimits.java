package com.Pink_Cats.createentitycontrol.addition;

import com.Pink_Cats.createentitycontrol.Config;
import com.Pink_Cats.createentitycontrol.platform.ContraptionClusterPlatform;
import com.Pink_Cats.createentitycontrol.platform.StructureBlockInfoCompat;
import com.simibubi.create.content.contraptions.AssemblyException;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** One instance per contraption. A failed search must not affect the next assembly attempt. */
public final class ContraptionAssemblyLimits {
    private final Map<String, Integer> counts = new HashMap<>();
    private int minX, minY, minZ;
    private int maxX, maxY, maxZ;

    public ContraptionAssemblyLimits() {
        reset();
    }

    public void reset() {
        counts.clear();
        minX = minY = minZ = Integer.MAX_VALUE;
        maxX = maxY = maxZ = Integer.MIN_VALUE;
    }

    public void checkBlock(BlockPos pos, StructureTemplate.StructureBlockInfo info, Logger logger)
            throws AssemblyException {
        BlockState state = StructureBlockInfoCompat.state(info);
        String blockName = Config.blockName(state);
        if (Config.matchesAnyBlockSelector(Config.blocks_unmoved, state)) {
            EntityEnrollment.setControlStatus(8);
            throw AssemblyException.unmovableBlock(pos, state);
        }

        counts.merge(blockName, 1, Integer::sum);
        for (List<Object> entry : Config.blocksLimitValues) {
            String selector = (String) entry.get(0);
            int allowed = ((Number) entry.get(1)).intValue();
            int count = Config.countMatchingBlocks(counts, selector);
            if (count > allowed) {
                if (Config.debug_block_entity_problem) {
                    logger.info("{} count: {} allowed: {}", selector, count, allowed);
                }
                EntityEnrollment.setControlStatus(16);
                throw AssemblyExceptionHelper.limitSpecialBlock(pos, state,
                        BlockSelectorDetails.describeLimitSelector(selector, counts,
                                ContraptionClusterPlatform::translateBlockName));
            }
        }

        minX = Math.min(minX, pos.getX());
        minY = Math.min(minY, pos.getY());
        minZ = Math.min(minZ, pos.getZ());
        maxX = Math.max(maxX, pos.getX());
        maxY = Math.max(maxY, pos.getY());
        maxZ = Math.max(maxZ, pos.getZ());
        if (maxX - minX > Config.blockEntityXZMaxLength || maxY - minY > Config.blockEntityYMaxLength
                || maxZ - minZ > Config.blockEntityXZMaxLength) {
            EntityEnrollment.setControlStatus(32);
            throw AssemblyException.unmovableBlock(pos, state);
        }
    }

    public void checkStability() throws AssemblyException {
        if (!Config.enableBlockEntityExperimentPara) {
            return;
        }
        int totalValue = 0;
        int totalCount = 0;
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            totalValue += entry.getValue() * Config.resolveStability(entry.getKey());
            totalCount += entry.getValue();
        }
        System.setProperty("globalValue", Integer.toString(totalValue));
        System.setProperty("globalCount", Integer.toString(totalCount));
        if (totalValue > Config.block_entity_max_stabilize_count) {
            throw AssemblyException.structureTooLarge();
        }
    }
}
