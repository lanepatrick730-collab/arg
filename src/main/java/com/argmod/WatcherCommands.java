package com.argmod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class WatcherCommands {
    private static final SuggestionProvider<CommandSourceStack> POSES = (c, b) ->
            SharedSuggestionProvider.suggest(Arrays.stream(WatcherPose.values()).map(p -> p.id), b);
    private static final SuggestionProvider<CommandSourceStack> MODES = (c, b) ->
            SharedSuggestionProvider.suggest(Arrays.stream(WatcherMode.values()).map(m -> m.id), b);
    private static final SuggestionProvider<CommandSourceStack> PRESETS = (c, b) ->
            SharedSuggestionProvider.suggest(Arrays.stream(TerrainTools.Preset.values()).map(p -> p.id), b);

    private static final SimpleCommandExceptionType NONE = new SimpleCommandExceptionType(
            Component.literal("No Watcher found. Use /watcher spawn first."));
    private static final SimpleCommandExceptionType BAD = new SimpleCommandExceptionType(
            Component.literal("Unknown name. Press Tab to see the options."));

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("watcher")
            .then(Commands.literal("spawn").executes(c -> spawn(c, WatcherPose.STANDING_TILT))
                .then(Commands.argument("pose", StringArgumentType.word()).suggests(POSES)
                    .executes(c -> spawn(c, pose(c)))))
            .then(Commands.literal("pose")
                .then(Commands.argument("pose", StringArgumentType.word()).suggests(POSES)
                    .executes(c -> applyPose(c, false))))
            .then(Commands.literal("poseall")
                .then(Commands.argument("pose", StringArgumentType.word()).suggests(POSES)
                    .executes(c -> applyPose(c, true))))
            .then(Commands.literal("next").executes(WatcherCommands::nextPose))
            .then(Commands.literal("mode")
                .then(Commands.argument("mode", StringArgumentType.word()).suggests(MODES)
                    .executes(WatcherCommands::mode)))
            .then(Commands.literal("goto").executes(WatcherCommands::gotoLook))
            .then(Commands.literal("here").executes(c -> relocate(c, 3.0)))
            .then(Commands.literal("behind").executes(c -> relocate(c, -3.0)))
            .then(Commands.literal("look").executes(WatcherCommands::look))
            .then(Commands.literal("remove").executes(WatcherCommands::remove))
            .then(Commands.literal("poses").executes(c -> {
                c.getSource().sendSuccess(() -> Component.literal("Poses: " +
                        String.join(", ", Arrays.stream(WatcherPose.values()).map(p -> p.id).toList())), false);
                return 1;
            })));

        d.register(Commands.literal("arg")
            .then(Commands.literal("terrain")
                .then(Commands.argument("preset", StringArgumentType.word()).suggests(PRESETS)
                    .executes(c -> terrain(c, 32))
                    .then(Commands.argument("radius", IntegerArgumentType.integer(4, 96))
                        .executes(c -> terrain(c, IntegerArgumentType.getInteger(c, "radius"))))))
            .then(Commands.literal("undo").executes(c -> {
                int n = TerrainTools.undo();
                if (n < 0) { c.getSource().sendFailure(Component.literal("Nothing to undo.")); return 0; }
                c.getSource().sendSuccess(() -> Component.literal("Restored " + n + " blocks."), true);
                return n;
            })));
    }

    // ---------------------------------------------------------------- watcher

    private static WatcherPose pose(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        WatcherPose p = WatcherPose.byId(StringArgumentType.getString(c, "pose"));
        if (p == null) throw BAD.create();
        return p;
    }

    private static List<WatcherEntity> all(CommandSourceStack s) throws CommandSyntaxException {
        ServerPlayer pl = s.getPlayerOrException();
        return s.getLevel().getEntitiesOfClass(WatcherEntity.class, pl.getBoundingBox().inflate(512));
    }

    private static WatcherEntity nearest(CommandSourceStack s) throws CommandSyntaxException {
        ServerPlayer pl = s.getPlayerOrException();
        return all(s).stream().min(Comparator.comparingDouble(w -> w.distanceToSqr(pl)))
                .orElseThrow(NONE::create);
    }

    private static float yawToward(Vec3 from, Vec3 to) {
        return (float) (Mth.atan2(to.z - from.z, to.x - from.x) * 180.0 / Math.PI) - 90.0f;
    }

    /** Puts the Watcher at pos; ceiling poses are snapped up to the first solid block above. */
    private static void place(WatcherEntity w, ServerLevel l, Vec3 pos, float yaw) {
        double y = pos.y;
        if (w.getWatcherPose().ceiling) {
            BlockPos.MutableBlockPos m = BlockPos.containing(pos.x, pos.y + 1, pos.z).mutable();
            int i = 0;
            while (i++ < 24 && l.getBlockState(m).getCollisionShape(l, m).isEmpty()) m.move(0, 1, 0);
            y = m.getY() - w.getBbHeight();
        }
        w.setPos(pos.x, y, pos.z);
        w.setYRot(yaw);
        w.setYHeadRot(yaw);
        w.setYBodyRot(yaw);
        w.getNavigation().stop();
    }

    private static int spawn(CommandContext<CommandSourceStack> c, WatcherPose pose) throws CommandSyntaxException {
        CommandSourceStack s = c.getSource();
        ServerLevel l = s.getLevel();
        ServerPlayer pl = s.getPlayerOrException();
        Vec3 look = pl.getLookAngle();
        Vec3 pos = pl.position().add(look.x * 5, 0, look.z * 5);
        WatcherEntity w = ArgHorrorMod.WATCHER.create(l, EntitySpawnReason.COMMAND);
        if (w == null) return 0;
        w.setWatcherPose(pose);
        place(w, l, pos, yawToward(pos, pl.position()));
        l.addFreshEntity(w);
        s.sendSuccess(() -> Component.literal("Spawned a Watcher (" + pose.id + ")."), false);
        return 1;
    }

    private static int applyPose(CommandContext<CommandSourceStack> c, boolean everyone) throws CommandSyntaxException {
        CommandSourceStack s = c.getSource();
        WatcherPose p = pose(c);
        List<WatcherEntity> targets = everyone ? all(s) : List.of(nearest(s));
        for (WatcherEntity w : targets) {
            w.setWatcherPose(p);
            place(w, s.getLevel(), w.position(), w.getYRot());
        }
        s.sendSuccess(() -> Component.literal("Pose: " + p.id + " (" + targets.size() + ")"), false);
        return targets.size();
    }

    private static int nextPose(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        WatcherEntity w = nearest(c.getSource());
        WatcherPose p = WatcherPose.byOrdinal(w.getWatcherPose().ordinal() + 1);
        w.setWatcherPose(p);
        place(w, c.getSource().getLevel(), w.position(), w.getYRot());
        c.getSource().sendSuccess(() -> Component.literal("Pose: " + p.id), false);
        return 1;
    }

    private static int mode(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        WatcherMode m = WatcherMode.byId(StringArgumentType.getString(c, "mode"));
        if (m == null) throw BAD.create();
        List<WatcherEntity> list = all(c.getSource());
        list.forEach(w -> w.setMode(m));
        c.getSource().sendSuccess(() -> Component.literal("Mode: " + m.id + " (" + list.size() + ")"), false);
        return list.size();
    }

    private static int gotoLook(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        CommandSourceStack s = c.getSource();
        ServerPlayer pl = s.getPlayerOrException();
        WatcherEntity w = nearest(s);
        HitResult hit = pl.pick(64.0, 1.0f, false);
        Vec3 pos = hit.getLocation();
        place(w, s.getLevel(), pos, yawToward(pos, pl.position()));
        return 1;
    }

    private static int relocate(CommandContext<CommandSourceStack> c, double dist) throws CommandSyntaxException {
        CommandSourceStack s = c.getSource();
        ServerPlayer pl = s.getPlayerOrException();
        WatcherEntity w = nearest(s);
        Vec3 look = pl.getLookAngle();
        Vec3 pos = pl.position().add(look.x * dist, 0, look.z * dist);
        place(w, s.getLevel(), pos, yawToward(pos, pl.position()));
        return 1;
    }

    private static int look(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer pl = c.getSource().getPlayerOrException();
        WatcherEntity w = nearest(c.getSource());
        w.lookAt(EntityAnchorArgument.Anchor.EYES, pl.getEyePosition());
        w.setYBodyRot(w.getYRot());
        w.setYHeadRot(w.getYRot());
        return 1;
    }

    private static int remove(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        List<WatcherEntity> list = all(c.getSource());
        list.forEach(WatcherEntity::discard);
        c.getSource().sendSuccess(() -> Component.literal("Removed " + list.size() + " Watcher(s)."), false);
        return list.size();
    }

    // ---------------------------------------------------------------- terrain

    private static int terrain(CommandContext<CommandSourceStack> c, int radius) throws CommandSyntaxException {
        TerrainTools.Preset p = TerrainTools.Preset.byId(StringArgumentType.getString(c, "preset"));
        if (p == null) throw BAD.create();
        CommandSourceStack s = c.getSource();
        ServerPlayer pl = s.getPlayerOrException();
        int n = TerrainTools.apply(s.getLevel(), pl.blockPosition(), radius, p);
        s.sendSuccess(() -> Component.literal("Terrain '" + p.id + "': " + n + " blocks changed. /arg undo reverts it."), true);
        return n;
    }
}
