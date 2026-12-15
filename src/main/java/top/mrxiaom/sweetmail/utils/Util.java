package top.mrxiaom.sweetmail.utils;

import com.google.common.collect.Lists;
import com.google.common.io.ByteArrayDataOutput;
import de.tr7zw.changeme.nbtapi.NBT;
import de.tr7zw.changeme.nbtapi.iface.ReadWriteNBT;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import top.mrxiaom.sweetmail.SweetMail;
import top.mrxiaom.sweetmail.api.IAdventureHandler;
import top.mrxiaom.sweetmail.depend.Mythic;
import top.mrxiaom.sweetmail.depend.PAPI;
import top.mrxiaom.sweetmail.utils.adventure.DefaultAdventureHandler;

import java.io.*;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.function.Consumer;

public class Util {
    private static IAdventureHandler handler;
    private static PlayerNameCache playerNameCache;

    public static void init(SweetMail plugin) {
        handler = new DefaultAdventureHandler(plugin);
        MiniMessageConvert.init(plugin, handler);
        playerNameCache = new PlayerNameCache(plugin);
        PAPI.init();
        Mythic.load();
        ItemStackUtil.init();
    }

    public static void dispatchCommand(@NotNull CommandSender sender, @NotNull String commandLine) {
        Bukkit.dispatchCommand(sender, commandLine);
    }

    @Nullable
    public static InventoryHolder getHolder(Inventory inv) {
        return inv.getHolder();
    }

    public static List<Character> toCharList(String s) {
        List<Character> list = new ArrayList<>();
        char[] array = s.toCharArray();
        for (char c : array) {
            list.add(c);
        }
        return list;
    }

    public static Duration parseDuration(String s) {
        try {
            s = s.toUpperCase().replace("D","DT");
            if (!s.contains("DT")) s = "T" + s;
            if (s.endsWith("T")) s = s.substring(0, s.length() - 1);
            return Duration.parse("P" + s);
        } catch (DateTimeParseException ignored){
            return null;
        }
    }

    public static String consumeString(String[] array, int startIndex) {
        if (startIndex >= array.length) return "";
        StringBuilder sb = new StringBuilder(array[startIndex]);
        for (int i = startIndex + 1; i < array.length; i++) {
            sb.append(" ").append(array[i]);
        }
        return sb.toString();
    }

    public static boolean mkdirs(File folder) {
        return folder.mkdirs();
    }

    public static void onDisable() {
    }

    public static Component miniMessage(String s) {
        return MiniMessageConvert.miniMessage(s);
    }

    public static String miniMessage(Component s) {
        return MiniMessageConvert.miniMessage(s);
    }

    public static List<Component> toMiniMessage(List<String> list) {
        List<Component> components = new ArrayList<>();
        for (String s : list) {
            components.add(MiniMessageConvert.miniMessage(s));
        }
        return components;
    }

    public static Audience adventure(CommandSender sender) {
        return handler.of(sender);
    }

    public static void sendTitle(Player player, String title, String subTitle, int fadeIn, int stay, int fadeOut) {
        adventure(player).showTitle(Title.title(
                miniMessage(title), miniMessage(subTitle), Title.Times.times(
                        Duration.ofMillis(fadeIn * 50L),
                        Duration.ofMillis(stay * 50L),
                        Duration.ofMillis(fadeOut * 50L)
                )
        ));
    }

    public static Book legacyBook(List<String> pages, String author) {
        List<Component> bookPages = pages.isEmpty()
                ? Lists.newArrayList(Component.empty())
                : Util.toMiniMessage(pages);
        return Book.book(Component.text("SweetMail"), Component.text(author), bookPages);
    }

    public static void openBook(Player player, Book book) {
        BookPreview1_12.open(player, book);
    }

    @Deprecated
    public static void openBookLegacy(Player player, Book book) {
        openBook(player, book);
    }

    public static void sendMessage(CommandSender sender, String message) {
        adventure(sender).sendMessage(miniMessage(message));
    }

    public static void sendMessage(CommandSender sender, Component message) {
        adventure(sender).sendMessage(message);
    }

    public static void sendActionBar(Player player, String message) {
        adventure(player).sendActionBar(miniMessage(message));
    }

    @SuppressWarnings({"UnstableApiUsage"})
    public static void updateInventory(Player player) {
        player.updateInventory();
    }

    public static long toTimestamp(LocalDateTime time) {
        ZoneId zoneId = ZoneId.systemDefault();
        return time.toEpochSecond(zoneId.getRules().getOffset(Instant.EPOCH)) * 1000L;
    }

    public static LocalDateTime fromTimestamp(long timestampMills) {
        long seconds = timestampMills / 1000L;
        ZoneId zoneId = ZoneId.systemDefault();
        Instant instant = Instant.ofEpochSecond(seconds);
        return LocalDateTime.ofInstant(instant, zoneId.getRules().getOffset(Instant.EPOCH));
    }

    public static ByteArrayDataOutput newDataOutput() {
        return new ByteArrayDataOutputStream(new ByteArrayOutputStream());
    }

    public static String getPlayerName(String s) {
        if (SweetMail.getInstance().isOnlineMode()) {
            OfflinePlayer offline = getOfflinePlayer(s).orElse(null);
            return offline == null || offline.getName() == null ? s : offline.getName();
        }
        return s;
    }

    private static Set<String> offlineNameCache;
    public static List<String> getOfflinePlayers(String input) {
        return playerNameCache.getOfflinePlayerNames(input.toLowerCase(), 32);
    }

    public static List<OfflinePlayer> getOfflinePlayers() {
        return Lists.newArrayList(Bukkit.getOfflinePlayers());
    }

    public static Optional<OfflinePlayer> getOfflinePlayer(String name) {
        //noinspection deprecation
        OfflinePlayer p = Bukkit.getOfflinePlayer(name);
        return Optional.of(p);
    }

    public static Optional<OfflinePlayer> getOfflinePlayer(UUID uuid) {
        OfflinePlayer p = Bukkit.getOfflinePlayer(uuid);
        String name = p.getName();
        if (name == null || name.isEmpty()) {
            // 名字为空代表未加载
            return Optional.empty();
        } else {
            return Optional.of(p);
        }
    }

    public static Optional<OfflinePlayer> getOfflinePlayerByNameOrUUID(String s) {
        if (SweetMail.getInstance().isOnlineMode()) {
            try {
                UUID uuid = UUID.fromString(s);
                return getOfflinePlayer(uuid);
            } catch (IllegalArgumentException e) {
                return Optional.empty();
            }
        } else {
            return getOfflinePlayer(s);
        }
    }

    public static Optional<Player> getOnlinePlayer(String name) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getName().equalsIgnoreCase(name)) return Optional.of(player);
        }
        return Optional.empty();
    }

    public static Optional<Player> getOnlinePlayerByNameOrUUID(String name) {
        boolean online = SweetMail.getInstance().isOnlineMode();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (online) {
                if (player.getUniqueId().toString().replace("-", "").equals(name)) return Optional.of(player);
            } else {
                if (player.getName().equalsIgnoreCase(name)) return Optional.of(player);
            }
        }
        return Optional.empty();
    }

    public static Player getAnyPlayerOrNull() {
        Iterator<? extends Player> i = Bukkit.getOnlinePlayers().iterator();
        return i.hasNext() ? i.next() : null;
    }

    public static Optional<Double> parseDouble(String s) {
        if (s == null) return Optional.empty();
        try {
            return Optional.of(Double.parseDouble(s));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    public static Optional<Integer> parseInt(String s) {
        if (s == null) return Optional.empty();
        try {
            return Optional.of(Integer.parseInt(s));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    public static Optional<Long> parseLong(String s) {
        if (s == null) return Optional.empty();
        try {
            return Optional.of(Long.parseLong(s));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    public static <T extends Enum<?>> T valueOr(Class<T> c, String s, T def) {
        if (s == null) return def;
        for (T t : c.getEnumConstants()) {
            if (t.name().equalsIgnoreCase(s)) return t;
        }
        return def;
    }

    public static boolean isPresent(String className) {
        try {
            Class.forName(className);
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        }
    }

    public static ItemStack modify(ItemStack item, Consumer<ReadWriteNBT> consumer) {
        NBT.modify(item, consumer::accept);
        return item;
    }

    public static class ByteArrayDataOutputStream implements ByteArrayDataOutput {
        final DataOutput output;
        final ByteArrayOutputStream byteArrayOutputStream;

        ByteArrayDataOutputStream(ByteArrayOutputStream byteArrayOutputStream) {
            this.byteArrayOutputStream = byteArrayOutputStream;
            this.output = new DataOutputStream(byteArrayOutputStream);
        }

        public void write(int b) {
            try {
                this.output.write(b);
            } catch (IOException var3) {
                throw new AssertionError(var3);
            }
        }

        public void write(@NotNull byte[] b) {
            try {
                this.output.write(b);
            } catch (IOException var3) {
                throw new AssertionError(var3);
            }
        }

        public void write(@NotNull byte[] b, int off, int len) {
            try {
                this.output.write(b, off, len);
            } catch (IOException var5) {
                throw new AssertionError(var5);
            }
        }

        public void writeBoolean(boolean v) {
            try {
                this.output.writeBoolean(v);
            } catch (IOException var3) {
                throw new AssertionError(var3);
            }
        }

        public void writeByte(int v) {
            try {
                this.output.writeByte(v);
            } catch (IOException var3) {
                throw new AssertionError(var3);
            }
        }

        public void writeBytes(@NotNull String s) {
            try {
                this.output.writeBytes(s);
            } catch (IOException var3) {
                throw new AssertionError(var3);
            }
        }

        public void writeChar(int v) {
            try {
                this.output.writeChar(v);
            } catch (IOException var3) {
                throw new AssertionError(var3);
            }
        }

        public void writeChars(@NotNull String s) {
            try {
                this.output.writeChars(s);
            } catch (IOException var3) {
                throw new AssertionError(var3);
            }
        }

        public void writeDouble(double v) {
            try {
                this.output.writeDouble(v);
            } catch (IOException var4) {
                throw new AssertionError(var4);
            }
        }

        public void writeFloat(float v) {
            try {
                this.output.writeFloat(v);
            } catch (IOException var3) {
                throw new AssertionError(var3);
            }
        }

        public void writeInt(int v) {
            try {
                this.output.writeInt(v);
            } catch (IOException var3) {
                throw new AssertionError(var3);
            }
        }

        public void writeLong(long v) {
            try {
                this.output.writeLong(v);
            } catch (IOException var4) {
                throw new AssertionError(var4);
            }
        }

        public void writeShort(int v) {
            try {
                this.output.writeShort(v);
            } catch (IOException var3) {
                throw new AssertionError(var3);
            }
        }

        public void writeUTF(@NotNull String s) {
            try {
                this.output.writeUTF(s);
            } catch (IOException var3) {
                throw new AssertionError(var3);
            }
        }

        @NotNull
        public byte[] toByteArray() {
            return this.byteArrayOutputStream.toByteArray();
        }
    }
}
