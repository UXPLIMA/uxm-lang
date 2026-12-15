package com.uxplima.lang.adapter.outbound;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.lang.application.port.LanguageStore;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StatementBinder;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public final class SqlLanguageStore implements LanguageStore {

    private final String table;
    private final String selectSql;
    private static final List<String> COLUMNS = List.of("player_id", "chosen", "client");

    private final Database database;
    private final Scheduler scheduler;
    private final Logger logger;

    public SqlLanguageStore(Database database, String table, Scheduler scheduler, Logger logger) {
        this.table = Objects.requireNonNull(table, "table");
        this.selectSql = "SELECT chosen, client FROM " + table + " WHERE player_id = ?";
        this.database = Objects.requireNonNull(database, "database");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Override
    public Known find(UUID player) {
        Objects.requireNonNull(player, "player");
        try {
            return database.transaction(sql -> sql.queryFirst(
                            selectSql,
                            statement -> statement.setString(1, player.toString()),
                            SqlLanguageStore::toKnown))
                    .orElseGet(Known::nothing);
        } catch (RuntimeException readFailed) {
            logger.warn("Cannot read the language of {}; they start in the default", player, readFailed);
            return Known.nothing();
        }
    }

    @Override
    public void save(UUID player, @Nullable Locale chosen, @Nullable Locale client) {
        Objects.requireNonNull(player, "player");
        String upsert = database.dialect().upsert(table, "player_id", COLUMNS);
        StatementBinder binder = statement -> {
            statement.setString(1, player.toString());
            statement.setString(2, tagOf(chosen));
            statement.setString(3, tagOf(client));
        };
        scheduler.async(() -> {
            try {
                database.inTransaction(sql -> sql.update(upsert, binder));
            } catch (RuntimeException writeFailed) {
                logger.warn("Cannot store the language of {}", player, writeFailed);
            }
        });
    }

    @Override
    public void close() {
        database.close();
    }

    private static Known toKnown(ResultSet row) throws SQLException {
        return new Known(localeOf(row.getString("chosen")), localeOf(row.getString("client")));
    }

    private static Optional<Locale> localeOf(@Nullable String tag) {
        if (tag == null || tag.isBlank()) {
            return Optional.empty();
        }
        Locale locale = Locale.forLanguageTag(tag.trim().replace('_', '-'));
        return locale.getLanguage().isEmpty() ? Optional.empty() : Optional.of(locale);
    }

    private static @Nullable String tagOf(@Nullable Locale locale) {
        return locale == null ? null : locale.toLanguageTag();
    }
}
