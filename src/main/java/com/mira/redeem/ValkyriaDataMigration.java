package com.mira.redeem;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;

/** Copy existing player data without deletion or overwriting a migrated file. */
final class ValkyriaDataMigration {
    private ValkyriaDataMigration() {}
    static void migrate(JavaPlugin plugin, String oldName) {
        Path targetRoot = plugin.getDataFolder().toPath().toAbsolutePath().normalize();
        Path parent = targetRoot.getParent();
        if (parent == null) return;
        Path oldRoot = parent.resolve(oldName);
        if (!Files.isDirectory(oldRoot)) return;
        try (Stream<Path> walk = Files.walk(oldRoot)) {
            for (Path from : walk.filter(Files::isRegularFile).toList()) {
                Path relative = oldRoot.relativize(from);
                Path to = targetRoot.resolve(relative).normalize();
                if (!to.startsWith(targetRoot)) throw new IOException("Unsafe path: " + relative);
                Files.createDirectories(to.getParent());
                if (Files.notExists(to)) {
                    Files.copy(from, to, StandardCopyOption.COPY_ATTRIBUTES);
                    if (relative.toString().equals("config.yml")) {
                        String original = Files.readString(to, StandardCharsets.UTF_8);
                        String updated = original.replace("&lMira ", "&lValkyria ");
                        if (!original.equals(updated)) Files.writeString(to, updated, StandardCharsets.UTF_8);
                    }
                }
            }
            plugin.getLogger().info(oldName + " data checked; original folder retained for rollback.");
        } catch (IOException e) {
            throw new IllegalStateException("Data migration failed for " + oldName, e);
        }
    }
}
