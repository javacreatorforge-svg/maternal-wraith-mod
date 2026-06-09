package com.redstonedev.iheardittoo.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.redstonedev.iheardittoo.entity.MaternalWraithEntity;
import com.redstonedev.iheardittoo.init.ModEntities;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;

public class IhitCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("ihit")
                .requires(src -> src.hasPermission(0))
                .then(Commands.literal("run")
                        .then(Commands.literal("stalk").executes(IhitCommand::runStalk))));
    }

    private static int runStalk(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack src = ctx.getSource();
        ServerPlayer player = src.getPlayer();
        if (player == null) { src.sendFailure(Component.literal("Must be run by a player.")); return 0; }
        ServerLevel level = src.getLevel();
        BlockPos origin = player.blockPosition();
        int x = origin.getX() + (level.random.nextInt(20) - 10);
        int z = origin.getZ() + (level.random.nextInt(20) - 10);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        MaternalWraithEntity e = ModEntities.MATERNAL_WRAITH.get().create(level);
        if (e == null) { src.sendFailure(Component.literal("Failed to spawn.")); return 0; }
        e.moveTo(x + 0.5, y, z + 0.5, level.random.nextFloat() * 360F, 0);
        e.setMode(MaternalWraithEntity.MODE_STALK);
        e.finalizeSpawn(level, level.getCurrentDifficultyAt(e.blockPosition()), MobSpawnType.COMMAND, null, null);
        level.addFreshEntity(e);
        src.sendSuccess(Component.literal("A Stalking Maternal Wraith is near."), false);
        return 1;
    }
}
