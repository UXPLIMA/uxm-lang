package com.uxplima.lang.adapter.outbound;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class NamedLanguagesTest {

    @TempDir
    Path folder;

    @Test
    void aLanguageWithAnIconIsDrawnWithIt() throws IOException {
        NamedLanguages languages = languages("icons {\n  default = \"BOOK\"\n  de = \"basehead:abc\"\n}\n");

        assertThat(languages.iconOf(Locale.GERMAN)).isEqualTo("basehead:abc");
    }

    @Test
    void aLanguageWithoutOneTakesTheDefault() throws IOException {
        NamedLanguages languages = languages("icons {\n  default = \"BOOK\"\n  de = \"basehead:abc\"\n}\n");

        assertThat(languages.iconOf(Locale.FRENCH)).isEqualTo("BOOK");
    }

    @Test
    void aFileWithNoIconsDrawsPaper() throws IOException {
        NamedLanguages languages = languages("names {\n  tr = \"Türkçe\"\n}\n");

        assertThat(languages.iconOf(Locale.forLanguageTag("tr"))).isEqualTo("PAPER");
        assertThat(languages.of(Locale.forLanguageTag("tr"))).isEqualTo("Türkçe");
    }

    private NamedLanguages languages(String text) throws IOException {
        Path file = folder.resolve("languages.conf");
        Files.writeString(file, text);
        return new NamedLanguages(file);
    }
}
