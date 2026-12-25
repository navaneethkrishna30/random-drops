package dev.randomdrops;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.regex.Pattern;

/** What every block drops in one run. The same seed always gives the same table. */
final class DropTable {
    /** Items that survival players cannot get, or that do nothing in their plain form. */
    private static final Pattern NEVER = Pattern.compile(".*_spawn_egg|.*command_block.*|structure_(block|void)|jigsaw|test_.*"
            + "|barrier|light|bedrock|debug_stick|knowledge_book|end_portal_frame|(trial_)?spawner|vault|reinforced_deepslate"
            + "|infested_.*|petrified_oak_slab|player_head|budding_amethyst|farmland|dirt_path"
            + "|(splash_|lingering_)?potion|tipped_arrow|enchanted_book|written_book|filled_map");
    private static final Pattern LOG = Pattern.compile("(oak|birch|spruce|jungle|acacia|dark_oak|mangrove|cherry)_log");
    /** One block of each group drops a log, so nobody is stuck without wood. */
    private static final List<Set<String>> STARTERS = List.of(
            Set.of("dirt", "grass_block", "short_grass"), Set.of("sand", "cactus", "dead_bush"));

    private final Map<Object, Item> drops = new HashMap<>();

    DropTable(long seed, FeatureFlagSet enabled) {
        List<Object> keys = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (block.defaultDestroyTime() >= 0 && !block.defaultBlockState().isAir() && !keys.contains(key(block))) keys.add(key(block));
        }
        List<Item> items = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item != Items.AIR && item.requiredFeatures().isSubsetOf(enabled) && !NEVER.matcher(name(item)).matches()) items.add(item);
        }
        Random random = new Random(seed);
        Collections.shuffle(items, random);
        for (int i = 0; i < keys.size(); i++) drops.put(keys.get(i), items.get(i % items.size()));

        List<Item> logs = new ArrayList<>(items.stream().filter(i -> LOG.matcher(name(i)).matches()).toList());
        Collections.shuffle(logs, random);
        for (Set<String> group : STARTERS) {
            List<Object> blocks = keys.stream().filter(k -> group.contains(k instanceof Item i ? name(i) : "")).toList();
            if (blocks.isEmpty() || logs.isEmpty()) continue;
            Item log = logs.removeFirst();
            Object starter = blocks.get(random.nextInt(blocks.size()));
            Item before = drops.get(starter);
            for (Object k : keys) {
                if (drops.get(k) != log) continue;
                drops.put(k, before); // trade places, so nothing gets lost
                break;
            }
            drops.put(starter, log);
        }
    }

    /** A torch on a wall is the same as one on the floor, so blocks with the same item share a drop. */
    private static Object key(Block block) {
        Item item = block.asItem();
        return item == Items.AIR ? block : item;
    }

    private static String name(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).getPath();
    }

    /** Null for blocks that cannot be broken. */
    Item of(Block block) {
        return drops.get(key(block));
    }

    int size() {
        return drops.size();
    }
}
