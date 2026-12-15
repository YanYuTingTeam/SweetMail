package top.mrxiaom.sweetmail.utils;

import de.tr7zw.changeme.nbtapi.NBTCompound;
import de.tr7zw.changeme.nbtapi.NBTContainer;
import de.tr7zw.changeme.nbtapi.NBTReflectionUtil;
import de.tr7zw.changeme.nbtapi.iface.ReadWriteNBTList;
import de.tr7zw.changeme.nbtapi.utils.nmsmappings.ReflectionMethod;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import top.mrxiaom.sweetmail.SweetMail;
import top.mrxiaom.sweetmail.utils.adventure.serializer.BungeeComponentSerializer;
import top.mrxiaom.sweetmail.utils.adventure.serializer.legacy.LegacyComponentSerializer;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

final class BookPreview1_12 {
    private static final String NMS = "net.minecraft.server.v1_12_R1.";

    private BookPreview1_12() {}

    static void open(Player player, Book book) {
        // Finish the inventory click transaction before closing its window.
        SweetMail.getInstance().getScheduler().runTask(() -> {
            if (!player.isOnline()) return;
            Object preview = createBook(book);
            player.closeInventory();
            sendPreview(player, preview);
        });
    }

    private static Object createBook(Book book) {
        NBTContainer item = new NBTContainer();
        item.setString("id", "minecraft:written_book");
        item.setByte("Count", (byte) 1);
        NBTCompound tag = item.getOrCreateCompound("tag");
        LegacyComponentSerializer legacy = LegacyComponentSerializer.legacySection();
        String title = legacy.serialize(book.title());
        tag.setString("title", title.substring(0, Math.min(title.length(), 32)));
        tag.setString("author", legacy.serialize(book.author()));
        tag.setBoolean("resolved", true);
        ReadWriteNBTList<String> pages = tag.getStringList("pages");
        for (Component page : book.pages()) {
            pages.add(BungeeComponentSerializer.serializeJson(page));
        }
        if (pages.isEmpty()) pages.add(BungeeComponentSerializer.serializeJson(Component.empty()));
        return NBTReflectionUtil.convertNBTCompoundtoNMSItem(item);
    }

    private static void sendPreview(Player player, Object book) {
        try {
            Object handle = ReflectionMethod.CRAFT_ENTITY_GET_HANDLE.run(player);
            Object connection = handle.getClass().getField("playerConnection").get(handle);
            Class<?> item = Class.forName(NMS + "ItemStack");
            Class<?> hand = Class.forName(NMS + "EnumHand");
            Method openBook = handle.getClass().getMethod("a", item, hand);
            Object mainHand = hand.getField("MAIN_HAND").get(null);
            Constructor<?> setSlot = Class.forName(NMS + "PacketPlayOutSetSlot")
                    .getConstructor(int.class, int.class, item);
            Method send = connection.getClass().getMethod("sendPacket", Class.forName(NMS + "Packet"));
            int slot = 36 + player.getInventory().getHeldItemSlot();
            Object held = ReflectionMethod.ITEMSTACK_NMSCOPY.run(null, player.getInventory().getItemInMainHand());
            Object restore = setSlot.newInstance(0, slot, held);
            send.invoke(connection, setSlot.newInstance(0, slot, book));
            try {
                // Vanilla sends MC|BOpen for the requested hand and leaves the server inventory untouched.
                openBook.invoke(handle, book, mainHand);
            } finally {
                send.invoke(connection, restore);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not open the Minecraft 1.12 book preview", e);
        }
    }
}
