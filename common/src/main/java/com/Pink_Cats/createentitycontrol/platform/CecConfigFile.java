package com.Pink_Cats.createentitycontrol.platform;

import com.Pink_Cats.createentitycontrol.Config;
import com.Pink_Cats.createentitycontrol.CreateEntityControl;
import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.io.ParsingException;
import com.electronwill.nightconfig.toml.TomlFormat;
import com.electronwill.nightconfig.toml.TomlParser;
import com.electronwill.nightconfig.toml.TomlWriter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.function.Consumer;

public final class CecConfigFile {
    public static final String FILE_NAME = CreateEntityControl.MODID + "-common.toml";

    private CecConfigFile() {}

    private static Path path() {
        return Config.configDirectory().resolve(FILE_NAME);
    }

    public static CommentedConfig read() throws IOException {
        return read(path());
    }

    private static CommentedConfig read(Path path) throws IOException {
        try (var reader = Files.newBufferedReader(path)) {
            return new TomlParser().parse(reader);
        }
    }

    // Only CEC owns this file; loader watchers must not apply or correct pending edits.
    public static CommentedConfig loadAtStartup(Consumer<CommentedConfig> correct) {
        Path path = path();
        try {
            if (Files.notExists(path)) {
                CommentedConfig defaults = TomlFormat.newConfig();
                correct.accept(defaults);
                Files.createDirectories(path.getParent());
                try (var writer = Files.newBufferedWriter(path, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
                    new TomlWriter().write(defaults, writer);
                }
                return defaults;
            }

            CommentedConfig data = read(path);
            // Keep startup compatibility with older files without rewriting the operator's edits.
            correct.accept(data);
            return data;
        } catch (IOException | ParsingException exception) {
            throw new IllegalStateException("Could not load " + path, exception);
        }
    }
}
