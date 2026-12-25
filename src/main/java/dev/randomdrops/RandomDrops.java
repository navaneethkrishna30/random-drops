package dev.randomdrops;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import dev.challengecore.Args;
import dev.challengecore.Challenge;
import dev.challengecore.ChallengeCore;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/** Every block drops one fixed random item. Each start shuffles them again, so nobody can use what they learned last time. */
public class RandomDrops implements ModInitializer {
    private static final int SHOWN = 15;
    /** On the overworld: the seed of this run. */
    private static final AttachmentType<Long> SEED = AttachmentRegistry.createPersistent(id("seed"), Codec.LONG);
    /** On the overworld: the blocks somebody has already broken in this run, oldest first. */
    private static final AttachmentType<List<String>> FOUND = AttachmentRegistry.createPersistent(id("found"), Codec.STRING.listOf());

    private static final Challenge CHALLENGE = Challenge.register("random-drops", "Random Drops",
            "Every block drops something else. The same block always drops the same thing.").onStart(RandomDrops::shuffle);
    private static DropTable table; // null until it is needed

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("random-drops", path);
    }

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> table = null);
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(Commands.literal("randomdrops")
                .executes(c -> found(c.getSource(), ""))
                .then(Commands.literal("find").then(Commands.argument("text", Args.text())
                        .executes(c -> found(c.getSource(), StringArgumentType.getString(c, "text")))))
                .then(Commands.literal("shuffle")
                        .requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                        .executes(c -> reshuffle(c.getSource())))));
    }

    private static void shuffle(MinecraftServer server) {
        server.overworld().setAttached(SEED, ThreadLocalRandom.current().nextLong());
        server.overworld().setAttached(FOUND, List.of());
        table = null;
    }

    private static DropTable table(MinecraftServer server) {
        if (table == null) table = new DropTable(server.overworld().getAttachedOrElse(SEED, 0L), server.overworld().enabledFeatures());
        return table;
    }

    /** What a block drops instead, or null to leave its drops alone. Called for every block that breaks. */
    public static List<ItemStack> replace(BlockState state, LootParams.Builder params, List<ItemStack> normal) {
        MinecraftServer server = params.getLevel().getServer();
        if (!CHALLENGE.isRunning(server)) return null;
        ServerPlayer player = params.getOptionalParameter(LootContextParams.THIS_ENTITY) instanceof ServerPlayer p ? p : null;
        // explosions, water and pistons count too, but only when it is on for everyone
        if (player != null ? !CHALLENGE.affects(player) : !CHALLENGE.isForEveryone(server)) return null;
        if (state.getBlock() instanceof ShulkerBoxBlock) return null; // its contents would be lost
        boolean half = state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) || state.hasProperty(BlockStateProperties.BED_PART);
        if (half && normal.isEmpty()) return null; // the other half drops it
        Item item = table(server).of(state.getBlock());
        if (item == null) return null;
        if (player != null) discover(server, player, state.getBlock(), item);
        return List.of(new ItemStack(item));
    }

    private static void discover(MinecraftServer server, ServerPlayer player, Block block, Item item) {
        List<String> found = server.overworld().getAttachedOrElse(FOUND, List.of());
        String name = BuiltInRegistries.BLOCK.getKey(block).toString();
        if (found.contains(name)) return;
        List<String> now = new ArrayList<>(found);
        now.add(name);
        server.overworld().setAttached(FOUND, List.copyOf(now));
        player.sendOverlayMessage(Component.literal("New: ").withStyle(ChatFormatting.GOLD).append(line(block, item)));
    }

    private static MutableComponent line(Block block, Item item) {
        return Component.empty().withStyle(ChatFormatting.WHITE).append(block.getName()).append(" drops ")
                .append(new ItemStack(item).getHoverName().copy().withStyle(ChatFormatting.GREEN));
    }

    /** What the players found out so far, newest first. With a text, only blocks or items whose name has it. */
    private static int found(CommandSourceStack source, String text) {
        MinecraftServer server = source.getServer();
        if (!CHALLENGE.isOn(server)) {
            source.sendFailure(Component.literal("Random Drops is off."));
            return 0;
        }
        String wanted = text.toLowerCase(Locale.ROOT);
        List<String> found = server.overworld().getAttachedOrElse(FOUND, List.of());
        List<Component> lines = new ArrayList<>();
        for (String name : found.reversed()) {
            Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(name));
            Item item = table(server).of(block);
            if (item == null) continue;
            Component line = line(block, item);
            if (line.getString().toLowerCase(Locale.ROOT).contains(wanted)) lines.add(line);
        }
        MutableComponent out = Component.literal(wanted.isEmpty()
                ? found.size() + " of " + table(server).size() + " drops found" : lines.size() + " found with \"" + text + "\"")
                .withStyle(ChatFormatting.GOLD);
        lines.stream().limit(SHOWN).forEach(l -> out.append("\n").append(l));
        if (lines.size() > SHOWN) out.append(Component.literal("\n" + (lines.size() - SHOWN) + " more. Search with /randomdrops find <text>")
                .withStyle(ChatFormatting.GRAY));
        source.sendSuccess(() -> out, false);
        return lines.size();
    }

    private static int reshuffle(CommandSourceStack source) {
        if (!CHALLENGE.isOn(source.getServer())) return ChallengeCore.report(source, CHALLENGE, false, "is off");
        shuffle(source.getServer());
        source.getServer().getPlayerList().broadcastSystemMessage(
                Component.literal("All drops are shuffled again.").withStyle(ChatFormatting.GOLD), false);
        return 1;
    }
}
