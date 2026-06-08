package net.arm.client.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader; // Импортируем загрузчик Fabric
import java.io.InputStreamReader;
import java.io.Writer;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class RemoteConfigManager {

    private static final String GITHUB_URL = "https://raw.githubusercontent.com/Akad4mka/KotaEvents/refs/heads/main/event_rules.json";
    private static RemoteRulesConfig remoteConfig = new RemoteRulesConfig();
    private static final Gson GSON = new Gson();


    private static final Gson PRETTY_GSON = new GsonBuilder().setPrettyPrinting().create();

    public static class RemoteRulesConfig {
        public List<ServerRule> rules = new ArrayList<>();
    }

    public static class ServerRule {
        public List<String> serverKeywords;
        public String regexPattern;
        public int nameGroup = -1;
        public int xGroup;
        public int yGroup;
        public int zGroup;
        public String colorHex;
        public String chatPrefix;
        public long durationMinutes = 30;
        public List<KeywordRule> keywordRules;
    }

    public static class KeywordRule {
        public String eventName;
        public List<List<String>> conditions;
    }

    public static void loadRemoteConfigAsync() {
        new Thread(() -> {
            try {
                System.out.println("[ArmEventClient] Загрузка удаленной конфигурации...");
                HttpURLConnection connection = (HttpURLConnection) new URL(GITHUB_URL).openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);

                if (connection.getResponseCode() == 200) {
                    try (InputStreamReader reader = new InputStreamReader(connection.getInputStream())) {
                        RemoteRulesConfig loaded = GSON.fromJson(reader, RemoteRulesConfig.class);
                        if (loaded != null) {
                            remoteConfig = loaded;
                            System.out.println("[ArmEventClient] Конфигурация с GitHub успешно применена!");

                            saveConfigToDisk(loaded);
                        }
                    }
                } else {
                    System.err.println("[ArmEventClient] GitHub вернул код ответа: " + connection.getResponseCode());
                }
            } catch (Exception e) {
                System.err.println("[ArmEventClient] Ошибка при скачивании конфига: " + e.getMessage());
            }
        }).start();
    }

    private static void saveConfigToDisk(RemoteRulesConfig config) {
        try {
            Path configDir = FabricLoader.getInstance().getConfigDir();
            Path cacheFile = configDir.resolve("event_rules_github.json");

            try (Writer writer = Files.newBufferedWriter(cacheFile)) {
                PRETTY_GSON.toJson(config, writer);
            }
            System.out.println("[ArmEventClient] Локальная копия конфига сохранена в: config/event_rules_github.json");
        } catch (Exception e) {
            System.err.println("[ArmEventClient] Не удалось сохранить копию конфига на диск: " + e.getMessage());
        }
    }

    public static RemoteRulesConfig getRemoteConfig() {
        return remoteConfig;
    }
}