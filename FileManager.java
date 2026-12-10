package fskmgenie;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.StandardCopyOption;

/** Small TXT-file helper. Managers keep ownership of their typed record arrays. */
public final class FileManager {
    /** Reads any number of nonblank lines into a growable ordinary array. */
    public String[] readLines(Path file) throws IOException {
        String[] records = new String[32];
        int count = 0;
        if (!Files.exists(file)) return new String[0];
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                if (count == records.length) records = java.util.Arrays.copyOf(records, records.length * 2);
                records[count++] = line;
            }
        }
        return java.util.Arrays.copyOf(records, count);
    }

    public int readLines(Path file, String[] destination) throws IOException {
        int count = 0;
        if (!Files.exists(file)) return count;
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                if (count == destination.length) throw new IOException("File exceeds configured record capacity: " + file);
                destination[count++] = line;
            }
        }
        return count;
    }

    public void writeLines(Path file, String[] records, int count) throws IOException {
        Path parent = file.getParent();
        if (parent != null) Files.createDirectories(parent);
        Path temporary = file.resolveSibling(file.getFileName().toString() + ".tmp");
        try (BufferedWriter writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            for (int i = 0; i < count; i++) {
                writer.write(records[i]);
                writer.newLine();
            }
        }
        try {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicFailure) {
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException replaceFailure) {
                replaceFailure.addSuppressed(atomicFailure);
                throw new IOException("Could not replace TXT data file " + file + ": " + replaceFailure.getMessage(), replaceFailure);
            }
        }
    }
}
