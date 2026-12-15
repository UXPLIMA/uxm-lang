package com.uxplima.lang.adapter.outbound.network;

import java.time.Duration;
import java.util.Objects;
import java.util.function.Consumer;

import com.uxplima.lang.adapter.outbound.PluginSettings;
import com.uxplima.uxmlib.redis.LettuceRedisBus;
import com.uxplima.uxmlib.redis.RedisBus;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;

public final class LettuceWire {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private LettuceWire() {}

    public static RedisBus open(PluginSettings.Redis where, Consumer<String> warn) {
        Objects.requireNonNull(where, "where");
        Objects.requireNonNull(warn, "warn");

        RedisURI.Builder uri = RedisURI.builder()
                .withHost(where.host())
                .withPort(where.port())
                .withDatabase(where.database())
                .withSsl(where.ssl())
                .withTimeout(TIMEOUT);
        if (!where.password().isEmpty()) {
            if (where.user().isEmpty()) {
                uri.withPassword(where.password().toCharArray());
            } else {
                uri.withAuthentication(where.user(), where.password().toCharArray());
            }
        }
        try {
            return new LettuceRedisBus(RedisClient.create(uri.build()), warn);
        } catch (RuntimeException unreachable) {
            throw new IllegalStateException(
                    "Cannot reach the Redis server at " + where.host() + ":" + where.port()
                            + ". Start it, or write another network.transport in config.conf.",
                    unreachable);
        }
    }
}
