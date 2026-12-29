package com.starspot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.network.PacketDistributor;

/** All game rules. Runs on the server only. */
public final class Observatory {
    /** Discoveries needed to be sent the tier 2, 3 and 4 blueprints. */
    private static final int[] UNLOCK = {5, 10, 16};

    private record Session(String target, BlockPos pos, int tier) {}
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    public static void use(ServerPlayer player, BlockPos pos, boolean radio) {
        Level level = player.level();
        CompoundTag data = data(player);

        if (player.isShiftKeyDown()) {
            status(player, data);
            return;
        }
        if (radio && player.getMainHandItem().is(StarSpot.PROBE.get())) {
            launchProbe(player, data, pos);
            return;
        }
        if (radio || data.getInt("sent") == 0) transmit(player, data);
        if (radio) {
            collectProbes(player, data);
        }

        int built = builtTier(level, pos, radio);
        if (built == 0) {
            say(player, radio
                    ? "Receiver incomplete: put an iron block under it and iron bars on its four sides."
                    : "Telescope incomplete: put an iron block under it and a glass block on top.", ChatFormatting.RED);
            return;
        }
        if (!level.canSeeSky(pos.above(radio ? 1 : 2))) {
            say(player, "The instrument needs open sky above it.", ChatFormatting.RED);
            return;
        }
        if (!radio && (level.isDay() || level.isRaining())) {
            say(player, "Optical telescopes need a clear night. The radio receiver works any time.", ChatFormatting.YELLOW);
            return;
        }

        int tier = Math.min(built, unlocked(data));
        CompoundTag found = data.getCompound("found");
        List<Targets.Target> open = new ArrayList<>();
        List<Targets.Target> fresh = new ArrayList<>();
        for (Targets.Target t : Targets.ALL) {
            if (t.radio() == radio && t.tier() <= tier) {
                open.add(t);
                if (!found.getBoolean(t.id())) fresh.add(t);
            }
        }
        List<Targets.Target> pool = fresh.isEmpty() ? open : fresh;
        Targets.Target target = pool.get(player.getRandom().nextInt(pool.size()));
        SESSIONS.put(player.getUUID(), new Session(target.id(), pos.immutable(), tier));

        // The client only gets the clues, never the name or the answer.
        PacketDistributor.sendToPlayer(player, new Net.Observe(radio, tier, target.star(), target.temp(),
                target.size(), target.anomaly(), target.clue(), tier - target.tier()));
    }

    public static void answer(ServerPlayer player, Net.Answer answer) {
        Session session = SESSIONS.remove(player.getUUID());
        if (session == null || player.blockPosition().distSqr(session.pos()) > 100) return;
        Targets.Target t = Targets.byId(session.target());
        CompoundTag data = data(player);
        CompoundTag found = data.getCompound("found");

        boolean typeOk = answer.kind() == t.type();
        boolean correct = typeOk && (!t.star() || answer.size() == t.size());
        boolean first = correct && !found.getBoolean(t.id());

        int pay = 0;
        if (correct) pay = first ? t.pay() * 2 : Math.max(1, t.pay() / 4);
        else if (typeOk) pay = t.pay() / 2;
        if (t.anomaly() != 0 && answer.anomaly() == t.anomaly()) pay += first ? t.pay() : 1;
        if (session.tier() == 4) pay *= 2;

        if (first) {
            found.putBoolean(t.id(), true);
            data.put("found", found);
            save(player, data);
        }

        String kind = t.star()
                ? Targets.STAR_TYPES[t.type()] + " " + Targets.SIZES[t.size()].toLowerCase()
                : Targets.BODY_TYPES[t.type()].toLowerCase();
        if (correct) {
            say(player, (first ? "New discovery: " : "Confirmed: ") + t.name() + " (" + kind + "). +" + pay + " emeralds.", ChatFormatting.GREEN);
        } else {
            say(player, "Not quite. That was a " + kind + ". +" + pay + " emeralds.", ChatFormatting.GOLD);
        }
        if (t.anomaly() != 0 && answer.anomaly() != t.anomaly()) {
            say(player, "You missed an anomaly: " + Targets.ANOMALIES[t.anomaly()].toLowerCase() + ".", ChatFormatting.GRAY);
        }
        give(player, pay);

        if (unlocked(data) > Math.max(1, data.getInt("sent"))) {
            if (player.level().getBlockState(session.pos()).is(StarSpot.RADIO.get())) transmit(player, data);
            else say(player, "Your radio receiver is picking up a transmission.", ChatFormatting.AQUA);
        }
    }

    /** How complete the structure around the control block is, from 0 (unusable) to 4. */
    private static int builtTier(Level level, BlockPos pos, boolean radio) {
        if (!level.getBlockState(pos.below()).is(Blocks.IRON_BLOCK)) return 0;
        if (radio) {
            if (!ring(level, pos, Blocks.IRON_BARS, new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}})) return 0;
            if (!ring(level, pos, Blocks.IRON_BARS, new int[][]{{1, 1}, {1, -1}, {-1, 1}, {-1, -1}})) return 1;
        } else {
            if (!level.getBlockState(pos.above()).is(Blocks.GLASS)) return 0;
            if (!ring(level, pos, Blocks.GLASS, new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}})) return 1;
        }
        if (!ring(level, pos, Blocks.EMERALD_BLOCK, new int[][]{{2, 0}, {-2, 0}, {0, 2}, {0, -2}})) return 2;
        if (!ring(level, pos, Blocks.GOLD_BLOCK, new int[][]{{2, 2}, {2, -2}, {-2, 2}, {-2, -2}})) return 3;
        return 4;
    }

    private static boolean ring(Level level, BlockPos pos, Block block, int[][] offsets) {
        for (int[] o : offsets) {
            if (!level.getBlockState(pos.offset(o[0], 0, o[1])).is(block)) return false;
        }
        return true;
    }

    private static int unlocked(CompoundTag data) {
        int found = data.getCompound("found").getAllKeys().size();
        int tier = 1;
        for (int needed : UNLOCK) if (found >= needed) tier++;
        return tier;
    }

    /** Hands out any blueprints the player has earned but not yet received. */
    private static void transmit(ServerPlayer player, CompoundTag data) {
        int sent = data.getInt("sent");
        while (sent < unlocked(data)) {
            sent++;
            String title = sent == 1 ? "Observer's Manual" : "Transmission " + (sent - 1);
            List<String> pages = switch (sent) {
                case 1 -> List.of(
                        "STAR SPOT\n\nRadio: iron block underneath, iron bars on all 4 sides.\n\nOptical: iron block underneath, glass on top. Night only.",
                        "Right-click to observe. Sneak and right-click to see progress.\n\nStart with our own solar system.",
                        "Star types, hot to cool:\nO 30000K+\nB 10000-30000\nA 7500-10000\nF 6000-7500\nG 5200-6000\nK 3700-5200\nM under 3700",
                        "Absorption lines:\nwide = dwarf\nmedium = giant\nthin = supergiant\n\nPlanets: go by radius and density.");
                case 2 -> List.of("Signal received.\n\nRadio: add iron bars at the 4 diagonals.\n\nOptical: add glass on the 4 sides of the control block.",
                        "Now in range: the outer planets and the nearest stars.");
                case 3 -> List.of("Signal received.\n\nBoth instruments: add an emerald block 2 blocks out, north, south, east and west, level with the control block.",
                        "Now in range: brighter stars, and things that pulse and blink.");
                default -> List.of("Signal received.\n\nBoth instruments: add gold blocks at the 4 far corners (2 out, 2 across).\n\nThis links a space telescope. Pay doubles.",
                        "Deep space is open.\n\nSomething out there is counting: 2, 3, 5...");
            };
            ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
            book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(title), "Deep Space", 0,
                    pages.stream().map(p -> Filterable.passThrough((Component) Component.literal(p))).toList(), true));
            if (!player.getInventory().add(book)) player.drop(book, false);
            say(player, "Received: " + title, ChatFormatting.AQUA);
        }
        data.putInt("sent", sent);
        save(player, data);
    }

    private static void launchProbe(ServerPlayer player, CompoundTag data, BlockPos pos) {
        if (Math.min(builtTier(player.level(), pos, true), unlocked(data)) < 3) {
            say(player, "Probes need a tier 3 receiver to stay in contact.", ChatFormatting.RED);
            return;
        }
        collectProbes(player, data);
        if (!player.getAbilities().instabuild) player.getMainHandItem().shrink(1);
        data.putInt("probes", data.getInt("probes") + 1);
        data.putLong("probeDay", player.level().getDayTime() / 24000);
        save(player, data);
        say(player, "Probe launched. Visit a radio receiver on later days to collect its data.", ChatFormatting.AQUA);
    }

    private static void collectProbes(ServerPlayer player, CompoundTag data) {
        int probes = data.getInt("probes");
        long today = player.level().getDayTime() / 24000;
        long days = today - data.getLong("probeDay");
        if (probes == 0 || days <= 0) return;
        int pay = (int) Math.min(64, probes * days * 3);
        data.putLong("probeDay", today);
        save(player, data);
        give(player, pay);
        say(player, "Probe data sold for " + pay + " emeralds.", ChatFormatting.GREEN);
    }

    private static void status(ServerPlayer player, CompoundTag data) {
        CompoundTag found = data.getCompound("found");
        int tier = unlocked(data);
        say(player, "Discoveries: " + found.getAllKeys().size() + "/" + Targets.ALL.size() + ". Blueprint tier " + tier
                + (tier < 4 ? ". Next at " + UNLOCK[tier - 1] + " discoveries." : "."), ChatFormatting.AQUA);
        String names = String.join(", ", Targets.ALL.stream().filter(t -> found.getBoolean(t.id())).map(Targets.Target::name).toList());
        if (!names.isEmpty()) say(player, names, ChatFormatting.GRAY);
    }

    private static void give(ServerPlayer player, int emeralds) {
        while (emeralds > 0) {
            ItemStack stack = new ItemStack(Items.EMERALD, Math.min(64, emeralds));
            emeralds -= stack.getCount();
            if (!player.getInventory().add(stack)) player.drop(stack, false);
        }
    }

    private static CompoundTag data(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(StarSpot.MODID);
    }

    private static void save(Player player, CompoundTag data) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.put(StarSpot.MODID, data);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    private static void say(ServerPlayer player, String text, ChatFormatting color) {
        player.displayClientMessage(Component.literal(text).withStyle(color), false);
    }
}
