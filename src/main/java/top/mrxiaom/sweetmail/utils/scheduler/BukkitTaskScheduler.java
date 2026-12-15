package top.mrxiaom.sweetmail.utils.scheduler;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import top.mrxiaom.sweetmail.SweetMail;

import java.util.function.Consumer;

public class BukkitTaskScheduler implements IScheduler {
    private final SweetMail plugin;
    private final BukkitScheduler scheduler;

    public BukkitTaskScheduler(SweetMail plugin) {
        this.plugin = plugin;
        this.scheduler = plugin.getServer().getScheduler();
    }

    @Override
    public @NotNull IRunTask runTask(@NotNull Runnable runnable) {
        return scheduler.runTask(plugin, runnable)::cancel;
    }

    @Override
    public @NotNull IRunTask runTaskLater(@NotNull Runnable runnable, long delay) {
        return scheduler.runTaskLater(plugin, runnable, delay)::cancel;
    }

    @Override
    public @NotNull IRunTask runTaskTimer(@NotNull Runnable runnable, long delay, long period) {
        return scheduler.runTaskTimer(plugin, runnable, delay, period)::cancel;
    }

    @Override
    public @NotNull IRunTask runTaskAsync(@NotNull Runnable runnable) {
        return scheduler.runTaskAsynchronously(plugin, runnable)::cancel;
    }

    @Override
    public @NotNull IRunTask runTaskLaterAsync(@NotNull Runnable runnable, long delay) {
        return scheduler.runTaskLaterAsynchronously(plugin, runnable, delay)::cancel;
    }

    @Override
    public @NotNull IRunTask runTaskTimerAsync(@NotNull Runnable runnable, long delay, long period) {
        return scheduler.runTaskTimerAsynchronously(plugin, runnable, delay, period)::cancel;
    }

    @Override
    public <T extends Entity> void runAtEntity(@NotNull T entity, @NotNull Consumer<T> runnable) {
        runTask(() -> runnable.accept(entity));
    }

    @Override
    public <T extends Entity> @NotNull IRunTask runAtEntityLater(@NotNull T entity, @NotNull Consumer<T> runnable, long delay) {
        return runTaskLater(() -> runnable.accept(entity), delay);
    }

    @Override
    public <T extends Entity> @NotNull IRunTask runAtEntityTimer(@NotNull T entity, @NotNull Consumer<T> runnable, long delay, long period) {
        return runTaskTimer(() -> runnable.accept(entity), delay, period);
    }

    @Override
    public void runAtLocation(@NotNull Location location, @NotNull Consumer<Location> runnable) {
        runTask(() -> runnable.accept(location));
    }

    @Override
    public @NotNull IRunTask runAtLocationLater(@NotNull Location location, @NotNull Consumer<Location> runnable, long delay) {
        return runTaskLater(() -> runnable.accept(location), delay);
    }

    @Override
    public @NotNull IRunTask runAtLocationTimer(@NotNull Location location, @NotNull Consumer<Location> runnable, long delay, long period) {
        return runTaskTimer(() -> runnable.accept(location), delay, period);
    }

    @Override
    public void teleport(@NotNull Entity entity, @NotNull Location location, @NotNull PlayerTeleportEvent.TeleportCause cause, @Nullable Consumer<Entity> then) {
        Runnable teleport = () -> {
            entity.teleport(location, cause);
            if (then != null) then.accept(entity);
        };
        if (Bukkit.isPrimaryThread()) teleport.run();
        else runTask(teleport);
    }

    @Override
    public void teleport(@NotNull Entity entity, @NotNull Location location, @Nullable Consumer<Entity> then) {
        teleport(entity, location, PlayerTeleportEvent.TeleportCause.PLUGIN, then);
    }

    @Override
    public void openInventory(HumanEntity entity, Inventory inventory) {
        entity.openInventory(inventory);
    }

    @Override
    public void closeInventory(HumanEntity entity) {
        entity.closeInventory();
    }

    @Override
    public void cancelTasks() {
        scheduler.cancelTasks(plugin);
    }

}
