package com.uxplima.lang.adapter.outbound.network;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import com.uxplima.lang.application.port.LanguageBroadcast;
import com.uxplima.uxmlib.redis.RedisBus;
import org.jspecify.annotations.Nullable;

public final class RedisLanguageBroadcast implements LanguageBroadcast {

    private static final char FIELD = '\0';

    private static final int FIELDS = 3;

    private final RedisBus wire;
    private final String channel;
    private final String serverId;
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();

    public RedisLanguageBroadcast(RedisBus wire, String channel, String serverId) {
        this.wire = Objects.requireNonNull(wire, "wire");
        this.channel = Objects.requireNonNull(channel, "channel");
        this.serverId = Objects.requireNonNull(serverId, "serverId");
        wire.subscribe(channel, this::heard);
    }

    @Override
    public void changed(UUID player, @Nullable Locale locale) {
        Objects.requireNonNull(player, "player");
        String frame = serverId + FIELD + player + FIELD + (locale == null ? "" : locale.toLanguageTag());
        wire.publish(channel, frame.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public void onChange(Listener listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    private void heard(byte[] frame) {
        String[] fields = new String(frame, StandardCharsets.UTF_8).split(String.valueOf(FIELD), FIELDS);
        if (fields.length < FIELDS || fields[0].equals(serverId)) {
            return;
        }
        UUID player = playerOf(fields[1]);
        if (player == null) {
            return;
        }
        Locale locale = fields[2].isEmpty() ? null : Locale.forLanguageTag(fields[2]);
        for (Listener listener : listeners) {
            listener.changed(player, locale);
        }
    }

    private static @Nullable UUID playerOf(String written) {
        try {
            return UUID.fromString(written);
        } catch (IllegalArgumentException notAPlayer) {
            return null;
        }
    }

    @Override
    public void close() {
        listeners.clear();
        wire.close();
    }
}
