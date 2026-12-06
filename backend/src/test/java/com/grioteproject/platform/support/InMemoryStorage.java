package com.grioteproject.platform.support;

import com.grioteproject.platform.storage.domain.PrivateStorage;
import com.grioteproject.platform.storage.domain.StorageService;

import java.io.ByteArrayInputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Object storage in a map, for tests that only care whether a file was kept or removed. */
public class InMemoryStorage implements StorageService, PrivateStorage {

    private final Map<String, byte[]> files = new LinkedHashMap<>();
    private String lastName;
    private String lastType;

    /** The file name the most recent store call was given. */
    public String lastName() {
        return lastName;
    }

    /** The content type the most recent store call was given. */
    public String lastType() {
        return lastType;
    }

    public int count() {
        return files.size();
    }

    public boolean has(String key) {
        return files.containsKey(key);
    }

    @Override
    public String store(String originalName, byte[] content, String contentType) {
        String key = UUID.randomUUID().toString();
        lastName = originalName;
        lastType = contentType;
        files.put(key, content.clone());
        return key;
    }

    @Override
    public Optional<StoredObject> read(String key) {
        return Optional.ofNullable(files.get(key))
                .map(bytes -> new StoredObject(new ByteArrayInputStream(bytes), "application/octet-stream", bytes.length));
    }

    @Override
    public void delete(String key) {
        files.remove(key);
    }

    @Override
    public boolean reachable() {
        return true;
    }
}
