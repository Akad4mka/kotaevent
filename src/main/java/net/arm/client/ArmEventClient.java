package net.arm.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.arm.client.gui.EventConfigScreen;
import net.arm.client.render.WorldMarkerRenderer;
import net.arm.client.util.FunTimeEventParser;
import net.arm.client.util.HolyWorldEventParser;
import net.arm.client.util.ReallyWorldEventParser;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ArmEventClient implements ClientModInitializer {

    public static class Marker {
        public String name;
        public String x;
        public String y;
        public String z;
        public int color;
        public long expiryTime;

        public Marker(String name, String x, String y, String z, int color) {
            this(name, x, y, z, color, -1);
        }

        public Marker(String name, String x, String y, String z, int color, long expiryTime) {
            this.name = name;
            this.x = x;
            this.y = y;
            this.z = z;
            this.color = color;
            this.expiryTime = expiryTime;
        }

        public Marker(String name, String x, String y, String z) {
            this(name, x, y, z, 0xFF3A3F4B, -1);
        }
    }

    public static class Config {
        public boolean isEventEnabled = false;
        public boolean isAutoMarkersEnabled = false;
        public List<Marker> markers = new ArrayList<>();
        public float markerScale = 1.0f;
    }

    public static Config config = new Config();
    public static KeyBinding openEventGuiKey;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static void loadConfig() {
        Path configPath = getConfigPath();
        try {
            if (Files.exists(configPath)) {
                try (Reader reader = Files.newBufferedReader(configPath)) {
                    Config loaded = GSON.fromJson(reader, Config.class);
                    if (loaded != null) config = loaded;
                }
            } else {
                saveConfig();
            }
        } catch (Exception e) {
            System.err.println("Ошибка при загрузке ArmEventConfig: " + e.getMessage());
        }
    }

    public static void saveConfig() {
        Path configPath = getConfigPath();
        try {
            Files.createDirectories(configPath.getParent());
            try (Writer writer = Files.newBufferedWriter(configPath)) {
                GSON.toJson(config, writer);
            }
        } catch (Exception e) {
            System.err.println("Ошибка при сохранении ArmEventConfig: " + e.getMessage());
        }
    }

    private static Path getConfigPath() {
        return MinecraftClient.getInstance().runDirectory.toPath().resolve("config").resolve("arm_event_config.json");
    }

    @Override
    public void onInitializeClient() {
        loadConfig();

        openEventGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arm.open_event_gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                "category.arm.title"
        ));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("kotaevent")
                    .then(ClientCommandManager.literal("add")
                            .then(ClientCommandManager.argument("name", StringArgumentType.string())
                                    .then(ClientCommandManager.argument("x", StringArgumentType.word())
                                            .then(ClientCommandManager.argument("y", StringArgumentType.word())
                                                    .then(ClientCommandManager.argument("z", StringArgumentType.word())
                                                            .executes(context -> {
                                                                String name = StringArgumentType.getString(context, "name");
                                                                String x = StringArgumentType.getString(context, "x");
                                                                String y = StringArgumentType.getString(context, "y");
                                                                String z = StringArgumentType.getString(context, "z");

                                                                Marker newMarker = new Marker(name, x, y, z);
                                                                config.markers.add(newMarker);

                                                                config.markers.add(new ArmEventClient.Marker(name, x, y, z, 0xFF00E3D1));
                                                                saveConfig();

                                                                context.getSource().sendFeedback(Text.literal(
                                                                        "§a[KotaEvent] Метка '" + name + "' успешно добавлена на координаты " + x + " " + y + " " + z
                                                                ));
                                                                return 1;
                                                            })
                                                    )
                                            )
                                    )
                            )
                    )
            );
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openEventGuiKey.wasPressed()) {
                client.setScreen(new EventConfigScreen(Text.literal("Event Config")));
            }

            if (config.isEventEnabled && !config.markers.isEmpty()) {
                long currentTime = System.currentTimeMillis();
                boolean removed = config.markers.removeIf(marker -> marker.expiryTime != -1 && currentTime > marker.expiryTime);
                if (removed) {
                    saveConfig();
                }
            }
        });

        ClientReceiveMessageEvents.GAME.register((text, overlay) -> {
            if (config.isEventEnabled && config.isAutoMarkersEnabled) {
                String rawText = text.getString();
                FunTimeEventParser.handleChatMessage(rawText);
                HolyWorldEventParser.handleChatMessage(rawText);
                ReallyWorldEventParser.handleChatMessage(rawText);
            }
        });

        WorldRenderEvents.END.register(context -> {
            if (config.isEventEnabled && !config.markers.isEmpty()) {
                WorldMarkerRenderer.render(context, config.markers);
            }
        });
    }
}