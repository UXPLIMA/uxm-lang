package com.uxplima.lang.adapter.outbound;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.uxplima.uxmlib.config.HoconConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ServerNameTest {

    @TempDir
    Path folder;

    @Test
    void theOldServerIdBecomesTheServerName() throws IOException {
        Path file = folder.resolve("config.conf");
        Files.writeString(file, "network {\n  server-id = \"lobby-1\"\n}\n");

        assertThat(PluginSettings.bringUpToDate(file, getClass().getClassLoader()))
                .isTrue();

        HoconConfig config = HoconConfig.load(file);
        assertThat(config.getString("network.server-name", "")).isEqualTo("lobby-1");
        assertThat(config.nodeAt("network", "server-id").virtual()).isTrue();
    }

    @Test
    void aFileWithTheNewNameKeepsIt() throws IOException {
        Path file = folder.resolve("config.conf");
        Files.writeString(file, "network {\n  server-name = \"lobby-2\"\n}\n");

        PluginSettings.bringUpToDate(file, getClass().getClassLoader());

        assertThat(HoconConfig.load(file).getString("network.server-name", "")).isEqualTo("lobby-2");
    }
}
