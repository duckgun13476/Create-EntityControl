package com.Pink_Cats.createentitycontrol;

import com.Pink_Cats.createentitycontrol.addition.BlockNamespaceSelector;
import com.pinkcats.torque.layer.TorqueLayer;
import com.pinkcats.torque.layer.net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Configuration and live assembly checks use the same ID, namespace and tag rules. */
final class BlockSelectors {
    private BlockSelectors() {}

    static boolean validLimit(Object entry) {
        return entry instanceof List<?> row && row.size() >= 2 && valid(row.get(0))
                && row.get(1) instanceof Number && (row.size() < 3 || row.get(2) instanceof Number);
    }

    static boolean valid(Object value) {
        if (!(value instanceof String selector)) {
            return false;
        }
        if (selector.startsWith("#")) {
            return parseId(selector.substring(1)) != null;
        }
        if (BlockNamespaceSelector.isWildcard(selector)) {
            return BlockNamespaceSelector.isValid(selector);
        }
        ResourceLocation id = parseId(selector);
        return id != null && (TorqueLayer.platform().registries().containsBlock(id)
                || Config.isBundledBlockSelector(selector));
    }

    private static ResourceLocation parseId(String text) {
        // Preserve Minecraft's default namespace when normalizing user input.
        var id = net.minecraft.resources.ResourceLocation.tryParse(text);
        return id == null || id.getPath().isEmpty() ? null : asId(id);
    }

    private static ResourceLocation asId(net.minecraft.resources.ResourceLocation id) {
        return ResourceLocation.fromNamespaceAndPath(id.getNamespace(), id.getPath());
    }

    static boolean matchesAny(Collection<String> selectors, BlockState state) {
        for (String selector : selectors) {
            if (matches(selector, state)) {
                return true;
            }
        }
        return false;
    }

    static boolean matches(String selector, String blockName) {
        if (selector == null || blockName == null) {
            return false;
        }
        if (BlockNamespaceSelector.isWildcard(selector)) {
            return BlockNamespaceSelector.matches(selector, blockName);
        }
        var id = net.minecraft.resources.ResourceLocation.tryParse(blockName);
        Block block = id == null ? null : Config.blockById(id);
        return block == null ? selector.equals(blockName) : matches(selector, block.defaultBlockState());
    }

    static boolean matches(String selector, BlockState state) {
        if (selector == null || state == null) {
            return false;
        }
        if (!selector.startsWith("#")) {
            String blockName = Config.blockName(state);
            return BlockNamespaceSelector.isWildcard(selector)
                    ? BlockNamespaceSelector.matches(selector, blockName)
                    : selector.equals(blockName);
        }

        ResourceLocation tag = parseId(selector.substring(1));
        if (tag == null) {
            return false;
        }
        var registries = TorqueLayer.platform().registries();
        if (registries.isBlockInTag(asId(Config.blockId(state)), tag)) {
            return true;
        }
        // A wall torch and its inventory item, for example, have different registry IDs.
        Item item = state.getBlock().asItem();
        return item != Items.AIR && registries.isItemInTag(asId(Config.itemId(item)), tag);
    }

    static int count(Map<String, Integer> counts, String selector) {
        int total = 0;
        for (var entry : counts.entrySet()) {
            if (matches(selector, entry.getKey())) {
                total += entry.getValue();
            }
        }
        return total;
    }

    static int stability(String blockName) {
        for (List<Object> rule : Config.blocksLimitValues) {
            if (rule.size() > 2 && matches((String) rule.get(0), blockName)) {
                return ((Number) rule.get(2)).intValue();
            }
        }
        return 100;
    }
}
