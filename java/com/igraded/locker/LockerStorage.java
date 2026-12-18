package com.igraded.locker;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.regex.Pattern;

public class LockerStorage {

    public record Stored(String storedName, long size) {
    }

    private static final Pattern STORED_NAME =
            Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

    private final Path root;

    public LockerStorage(Path root) {
        this.root = root.toAbsolutePath().normalize();
    }

    public Stored save(long ownerId, InputStream in) throws IOException {
        Path dir = ownerDir(ownerId);
        Files.createDirectories(dir);

        String storedName = UUID.randomUUID().toString();
        Path target = dir.resolve(storedName);
        try {
            long size = Files.copy(in, target);
            return new Stored(storedName, size);
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(target);
            throw e;
        }
    }

    public Path resolve(long ownerId, String storedName) {
        if (storedName == null || !STORED_NAME.matcher(storedName).matches()) {
            throw new IllegalArgumentException("Invalid stored file name");
        }
        return ownerDir(ownerId).resolve(storedName);
    }

    /** Returns true if a file was removed. */
    public boolean delete(long ownerId, String storedName) throws IOException {
        return Files.deleteIfExists(resolve(ownerId, storedName));
    }

    private Path ownerDir(long ownerId) {
        return root.resolve(Long.toString(ownerId));
    }
}
