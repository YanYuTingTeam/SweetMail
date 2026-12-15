package top.mrxiaom.sweetmail.utils.adventure.serializer;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.kyori.adventure.text.serializer.json.JSONOptions;
import net.kyori.adventure.text.serializer.json.legacyimpl.NBTLegacyHoverEventSerializer;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.chat.ComponentSerializer;

public class BungeeComponentSerializer {
    // Minecraft 1.12.2 uses data version 1343 and SNBT-backed hover events.
    private static final GsonComponentSerializer JSON = GsonComponentSerializer.builder()
            .options(JSONOptions.byDataVersion().at(1343))
            .legacyHoverEventSerializer(NBTLegacyHoverEventSerializer.get())
            .build();

    public static String serializeJson(Component input) {
        return JSON.serialize(input);
    }

    public static BaseComponent serialize(Component input) {
        String json = serializeJson(input);
        BaseComponent[] parts;
        try {
            parts = ComponentSerializer.parse(json);
        } catch (RuntimeException unsupportedComponent) {
            // 1.12 rejects newer click actions and object components when parsing chat JSON.
            parts = TextComponent.fromLegacyText(LegacyComponentSerializer.legacySection().serialize(input));
        }
        return parts.length == 1 ? parts[0] : new TextComponent(parts);
    }
}
