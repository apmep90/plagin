package com.example.rtp;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.ThreadLocalRandom;

public class RtpPlugin extends JavaPlugin implements CommandExecutor {

    private static final int MIN_RADIUS = 500;
    private static final int MAX_RADIUS = 5000;
    private static final int MAX_ATTEMPTS = 10;

    @Override
    public void onEnable() {
        if (getCommand("rtp") != null) {
            getCommand("rtp").setExecutor(this);
        }
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Команда доступна только игрокам.");
            return true;
        }

        player.sendMessage(Component.text("Поиск безопасного места...", NamedTextColor.YELLOW));
        findAndTeleport(player, player.getWorld(), 1);
        return true;
    }

    private void findAndTeleport(Player player, World world, int attempt) {
        if (!player.isOnline()) return;

        if (attempt > MAX_ATTEMPTS) {
            player.sendMessage(Component.text("Не удалось найти безопасную точку. Попробуйте ещё раз!", NamedTextColor.RED));
            return;
        }

        int x = getRandomCoord();
        int z = getRandomCoord();

        world.getChunkAtAsync(x >> 4, z >> 4).thenAccept(chunk -> {
            int y = world.getHighestBlockYAt(x, z);
            Block groundBlock = world.getBlockAt(x, y, z);

            if (isSafeBlock(groundBlock)) {
                Location target = new Location(world, x + 0.5, y + 1, z + 0.5, player.getLocation().getYaw(), player.getLocation().getPitch());
                player.teleportAsync(target).thenAccept(success -> {
                    if (success) {
                        player.sendMessage(Component.text("Вы телепортированы на координаты: ", NamedTextColor.GREEN)
                                .append(Component.text(x + ", " + (y + 1) + ", " + z, NamedTextColor.WHITE)));
                    }
                });
            } else {
                findAndTeleport(player, world, attempt + 1);
            }
        });
    }

    private int getRandomCoord() {
        int distance = ThreadLocalRandom.current().nextInt(MIN_RADIUS, MAX_RADIUS + 1);
        return ThreadLocalRandom.current().nextBoolean() ? distance : -distance;
    }

    private boolean isSafeBlock(Block block) {
        Material type = block.getType();
        if (block.isLiquid() || type == Material.AIR || type == Material.CACTUS || type == Material.MAGMA_BLOCK || type == Material.FIRE || type == Material.POWDER_SNOW) {
            return false;
        }
        Block feet = block.getRelative(0, 1, 0);
        Block head = block.getRelative(0, 2, 0);
        return feet.isPassable() && !feet.isLiquid() && head.isPassable() && !head.isLiquid();
    }
}
