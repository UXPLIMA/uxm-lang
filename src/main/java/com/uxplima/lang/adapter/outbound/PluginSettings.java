package com.uxplima.lang.adapter.outbound;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.text.language.LanguageSettings;
import org.jspecify.annotations.Nullable;

public final class PluginSettings {

    public static boolean bringUpToDate(Path file, ClassLoader resources) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(resources, "resources");
        if (!Files.isRegularFile(file)) {
            return false;
        }
        HoconConfig config = HoconConfig.load(file);
        boolean moved = renamed(config, "network.server-id", "network.server-name");
        boolean added = config.mergeDefaults("config.conf", resources);
        if (moved && !added) {
            config.save();
        }
        return moved || added;
    }

    static boolean renamed(HoconConfig config, String from, String to) {
        org.spongepowered.configurate.ConfigurationNode old = config.nodeAt((Object[]) from.split("\\."));
        org.spongepowered.configurate.ConfigurationNode now = config.nodeAt((Object[]) to.split("\\."));
        if (old.virtual() || !now.virtual()) {
            return false;
        }
        now.from(old);
        java.util.Objects.requireNonNull(old.parent(), "parent").removeChild(old.key());
        return true;
    }

    public record Network(Transport transport, String serverId, Redis redis) {

        public Network {
            Objects.requireNonNull(transport, "transport");
            Objects.requireNonNull(serverId, "serverId");
            Objects.requireNonNull(redis, "redis");
        }
    }

    public enum Transport {
        NONE,
        REDIS
    }

    public record Redis(
            String host, int port, String user, String password, int database, boolean ssl, String channel) {

        public Redis {
            Objects.requireNonNull(host, "host");
            Objects.requireNonNull(user, "user");
            Objects.requireNonNull(password, "password");
            Objects.requireNonNull(channel, "channel");
            if (port < 1 || port > 65535) {
                throw new IllegalArgumentException("network.redis.port must be a port number, got: " + port);
            }
        }
    }

    public record Effects(List<String> changed, List<String> already, List<String> reset) {

        public Effects {
            changed = List.copyOf(Objects.requireNonNull(changed, "changed"));
            already = List.copyOf(Objects.requireNonNull(already, "already"));
            reset = List.copyOf(Objects.requireNonNull(reset, "reset"));
        }
    }

    public record Snapshot(LanguageSettings language, StorageSettings storage, Network network, Effects effects) {

        public Snapshot {
            Objects.requireNonNull(language, "language");
            Objects.requireNonNull(storage, "storage");
            Objects.requireNonNull(network, "network");
            Objects.requireNonNull(effects, "effects");
        }

        public Locale defaultLocale() {
            return language.defaultLocale();
        }
    }

    private final Path file;

    private final List<Runnable> afterReload = new ArrayList<>();

    private volatile Snapshot current;

    public PluginSettings(Path file) {
        this.file = Objects.requireNonNull(file, "file");
        this.current = read();
    }

    public Snapshot current() {
        return current;
    }

    public void afterReload(Runnable action) {
        afterReload.add(Objects.requireNonNull(action, "action"));
    }

    public void reload() {
        this.current = read();
        for (Runnable action : afterReload) {
            action.run();
        }
    }

    private Snapshot read() {
        HoconConfig config = HoconConfig.load(file);
        Locale defaultLocale = localeOf(config.getString("language.default", "en"), Locale.ENGLISH);
        LanguageSettings language = new LanguageSettings(
                defaultLocale,
                config.getBoolean("language.follow-client", true),
                forcedLocale(config.getString("language.force", "")));
        return new Snapshot(language, storage(config), network(config), effects(config));
    }

    private static StorageSettings storage(HoconConfig config) {
        return StorageSettings.read(config, "storage", "languages.db", "uxmlang_");
    }

    private static Network network(HoconConfig config) {
        String named = config.getString("network.transport", "none").trim().toUpperCase(Locale.ROOT);
        Transport transport = named.isEmpty() ? Transport.NONE : Transport.valueOf(named);
        String serverId = config.getString("network.server-name", "").trim();
        return new Network(
                transport,
                serverId.isEmpty() ? UUID.randomUUID().toString() : serverId,
                new Redis(
                        config.getString("network.redis.host", "127.0.0.1"),
                        config.getInt("network.redis.port", 6379),
                        config.getString("network.redis.user", ""),
                        config.getString("network.redis.password", ""),
                        config.getInt("network.redis.database", 0),
                        config.getBoolean("network.redis.ssl", false),
                        config.getString("network.redis.channel", "uxmlang")));
    }

    private static @Nullable Locale forcedLocale(String tag) {
        return tag.isBlank() ? null : localeOf(tag, Locale.ENGLISH);
    }

    private static Locale localeOf(String tag, Locale fallback) {
        Locale locale = Locale.forLanguageTag(tag.trim().replace('_', '-'));
        return locale.getLanguage().isEmpty() ? fallback : locale;
    }

    private static Effects effects(HoconConfig config) {
        return new Effects(
                readActions(config, "changed", List.of("[message] @language.changed")),
                readActions(config, "already", List.of("[message] @language.already")),
                readActions(config, "reset", List.of("[message] @language.reset")));
    }

    private static List<String> readActions(HoconConfig config, String name, List<String> shipped) {
        if (config.nodeAt("effects", name).virtual()) {
            return shipped;
        }
        return List.copyOf(config.getList("effects." + name, String.class));
    }
}
