package top.mrxiaom.sweetmail.utils;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import top.mrxiaom.sweetmail.SweetMail;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

public class SkullsUtil {

    private static Field profileField;

    public static class Skull {
        private final Consumer<SkullMeta> applier;
        public Skull(Consumer<SkullMeta> applier) {
            this.applier = applier;
        }
        public void setSkull(SkullMeta meta) {
            applier.accept(meta);
        }
    }
    private static final Map<String, Skull> cached = new HashMap<>();
    public static ItemMeta setSkullBase64(ItemMeta meta, String base64) {
        if (meta instanceof SkullMeta) {
            Skull skull = cached.get(base64);
            if (skull == null) {
                skull = generateSkull(base64);
                if (skull != null) {
                    cached.put(base64, skull);
                } else {
                    return meta;
                }
            }
            skull.setSkull((SkullMeta) meta);
        }
        return meta;
    }

    @Nullable
    public static Skull generateSkull(@NotNull String base64) {
        if (base64.isEmpty()) return null;
        GameProfile profile = getGameProfile(base64);
        return new Skull(meta -> {
            try {
                if (profileField == null) {
                    profileField = meta.getClass().getDeclaredField("profile");
                    profileField.setAccessible(true);
                }
                profileField.set(meta, profile);
            } catch (ReflectiveOperationException e) {
                SweetMail.getInstance().warn("无法从 base64 加载头颅材质", e);
            }
        });
    }

    @NotNull
    private static GameProfile getGameProfile(@NotNull String base64) {
        GameProfile profile = new GameProfile(UUID.randomUUID(), "");
        profile.getProperties().put("textures", new Property("textures", base64));
        return profile;
    }

}
