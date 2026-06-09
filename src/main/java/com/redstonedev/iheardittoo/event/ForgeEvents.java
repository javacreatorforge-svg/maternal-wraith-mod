package com.redstonedev.iheardittoo.event;

import com.redstonedev.iheardittoo.command.IhitCommand;
import com.redstonedev.iheardittoo.entity.MaternalWraithEntity;
import com.redstonedev.iheardittoo.init.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class ForgeEvents {
    private static final Random RNG = new Random();
    private int tickCounter = 0;

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        IhitCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer() == null) return;
        tickCounter++;
        if (tickCounter % 100 != 0) return; // ~5s
        for (ServerLevel level : event.getServer().getAllLevels()) trySpawn(level);
    }

    private List<ServerPlayer> realPlayers(ServerLevel level) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : level.players())
            if (!p.isCreative() && !p.isSpectator() && p.isAlive()) out.add(p);
        return out;
    }

    private void trySpawn(ServerLevel level) {
        List<ServerPlayer> players = realPlayers(level);
        if (players.isEmpty()) return;
        boolean exists = !level.getEntities(ModEntities.MATERNAL_WRAITH.get(), e -> !e.isRemoved()).isEmpty();
        if (exists) return;                 // only one at a time
        if (RNG.nextInt(100) >= 10) return; // sometimes

        ServerPlayer player = players.get(RNG.nextInt(players.size()));
        BlockPos origin = player.blockPosition();
        for (int attempt = 0; attempt < 20; attempt++) {
            double a = RNG.nextDouble() * Math.PI * 2.0;
            double d = 14 + RNG.nextInt(14);
            int x = origin.getX() + (int) Math.round(Math.cos(a) * d);
            int z = origin.getZ() + (int) Math.round(Math.sin(a) * d);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            BlockPos c = new BlockPos(x, y, z);
            if (!level.getBlockState(c).isAir() || level.getBlockState(c.below()).isAir()) continue;
            MaternalWraithEntity e = ModEntities.MATERNAL_WRAITH.get().create(level);
            if (e == null) return;
            e.moveTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, level.random.nextFloat() * 360F, 0);
            // Stalks often; sometimes wanders to hunt.
            e.setMode(RNG.nextInt(100) < 70 ? MaternalWraithEntity.MODE_STALK : MaternalWraithEntity.MODE_HUNT);
            e.finalizeSpawn(level, level.getCurrentDifficultyAt(c), MobSpawnType.EVENT, null, null);
            level.addFreshEntity(e);
            return;
        }
    }
}
