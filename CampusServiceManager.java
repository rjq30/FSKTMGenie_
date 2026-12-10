package fskmgenie;

import java.io.IOException;
import java.nio.file.Path;

/** Owns the service array and its live-record counter. */
public final class CampusServiceManager {
    private CampusService[] services;
    private int serviceCount;
    private final FileManager files;
    private final Path file;

    public CampusServiceManager(int capacity, FileManager files, Path file) {
        services = new CampusService[capacity];
        this.files = files;
        this.file = file;
    }

    public void load() throws IOException {
        String[] lines = files.readLines(file);
        ensureCapacity(lines.length);
        int lineCount = lines.length;
        serviceCount = 0;
        for (int i = 0; i < lineCount; i++) {
            try {
                String[] fields = RecordCodec.decode(lines[i], 10);
                services[serviceCount] = new CampusService(fields[0], fields[1], fields[2], fields[3],
                        fields[4], fields[5], fields[6], fields[7], fields[8], fields[9]);
                serviceCount++;
            } catch (RuntimeException ex) {
                System.err.println("Skipped malformed service record " + (i + 1));
            }
        }
    }

    public CampusService[] search(String name, String category) {
        CampusService[] matches = new CampusService[serviceCount];
        int matchCount = 0;
        for (int i = 0; i < serviceCount; i++) {
            CampusService item = services[i];
            if (name != null && !item.getName().toLowerCase().contains(name.toLowerCase())) continue;
            if (category != null && !category.isBlank() && !item.getCategory().equalsIgnoreCase(category)) continue;
            matches[matchCount] = item;
            matchCount++;
        }
        return java.util.Arrays.copyOf(matches, matchCount);
    }

    public CampusService[] all() {
        return java.util.Arrays.copyOf(services, serviceCount);
    }

    public void add(CampusService service) throws IOException {
        ensureCapacity(serviceCount + 1);
        services[serviceCount] = service;
        serviceCount++;
        try {
            save();
        } catch (IOException ex) {
            serviceCount--;
            services[serviceCount] = null;
            throw ex;
        }
    }

    private void ensureCapacity(int required) {
        if (required <= services.length) return;
        int capacity = Math.max(1, services.length);
        while (capacity < required) {
            if (capacity > Integer.MAX_VALUE / 2) {
                capacity = required;
                break;
            }
            capacity *= 2;
        }
        services = java.util.Arrays.copyOf(services, capacity);
    }

    public void update(CampusService service) throws IOException {
        int index = indexOf(service.getId());
        if (index < 0) throw new RecordNotFoundException("Service not found");
        CampusService previous = services[index];
        services[index] = service;
        try {
            save();
        } catch (IOException ex) {
            services[index] = previous;
            throw ex;
        }
    }

    public void delete(String id) throws IOException {
        int index = indexOf(id);
        if (index < 0) throw new RecordNotFoundException("Service not found");
        CampusService removed = services[index];
        removeAt(index);
        try {
            save();
        } catch (IOException ex) {
            insertAt(index, removed);
            throw ex;
        }
    }

    private int indexOf(String id) {
        for (int i = 0; i < serviceCount; i++) if (services[i].getId().equals(id)) return i;
        return -1;
    }

    private void removeAt(int index) {
        for (int i = index; i < serviceCount - 1; i++) services[i] = services[i + 1];
        serviceCount--;
        services[serviceCount] = null;
    }

    private void insertAt(int index, CampusService service) {
        for (int i = serviceCount; i > index; i--) services[i] = services[i - 1];
        services[index] = service;
        serviceCount++;
    }

    private void save() throws IOException {
        String[] lines = new String[serviceCount];
        for (int i = 0; i < serviceCount; i++) {
            CampusService item = services[i];
            lines[i] = RecordCodec.encode(new String[]{item.getId(), item.getName(), item.getCategory(),
                    item.getDescription(), item.getBlock(), item.getFloor(), item.getHours(), item.getContact(),
                    item.getImagePath(), item.getNotes()});
        }
        files.writeLines(file, lines, serviceCount);
    }
}
