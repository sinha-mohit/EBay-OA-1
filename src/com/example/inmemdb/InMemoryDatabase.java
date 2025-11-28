package com.example.inmemdb;

import java.util.*;

public class InMemoryDatabase implements Database {
    // key -> field -> versions (append-only, sorted by ts ascending)
    private final Map<String, Map<String, List<VersionedValue>>> store = new HashMap<>();

    // Single responsibility: helpers to access nested maps
    private Map<String, List<VersionedValue>> fieldsForKey(String key) {
        Map<String, List<VersionedValue>> fields = store.get(key);
        if (fields == null) {
            fields = new HashMap<>();
            store.put(key, fields);
        }
        return fields;
    }

    private List<VersionedValue> versionsFor(String key, String field) {
        Map<String, List<VersionedValue>> fields = fieldsForKey(key);
        List<VersionedValue> versions = fields.get(field);
        if (versions == null) {
            versions = new ArrayList<>();
            fields.put(field, versions);
        }
        return versions;
    }

    @Override
    public void set(int timestamp, String key, String field, String value) {
        List<VersionedValue> versions = versionsFor(key, field);
        versions.add(new VersionedValue(timestamp, value, 0));
    }

    @Override
    public void setWithTTL(int timestamp, String key, String field, String value, int ttl) {
        int expiry = ttl > 0 ? timestamp + ttl : 0;
        List<VersionedValue> versions = versionsFor(key, field);
        versions.add(new VersionedValue(timestamp, value, expiry));
    }

    @Override
    public boolean compareAndSet(int timestamp, String key, String field, int expectedValue) {
        // Semantics: compare current visible value at "timestamp" to expectedValue.
        // If equal, set the field to the string representation of expectedValue (idempotent) and return true.
        // If not equal, return false.
        String cur = get(timestamp, key, field);
        if (cur == null) return false;
        try {
            int curInt = Integer.parseInt(cur);
            if (curInt == expectedValue) {
                // set a new version at given timestamp with same value (idempotent)
                set(timestamp, key, field, String.valueOf(expectedValue));
                return true;
            }
        } catch (NumberFormatException e) {
            return false;
        }
        return false;
    }

    @Override
    public boolean compareAndDelete(int timestamp, String key, String field, int expectedValue) {
        String cur = get(timestamp, key, field);
        if (cur == null) return false;
        try {
            int curInt = Integer.parseInt(cur);
            if (curInt == expectedValue) {
                // add tombstone (null value) at timestamp
                List<VersionedValue> versions = versionsFor(key, field);
                versions.add(new VersionedValue(timestamp, null, 0));
                return true;
            }
        } catch (NumberFormatException e) {
            return false;
        }
        return false;
    }

    @Override
    public String get(int timestamp, String key, String field) {
        Map<String, List<VersionedValue>> fields = store.get(key);
        if (fields == null) return null;
        List<VersionedValue> versions = fields.get(field);
        if (versions == null || versions.isEmpty()) return null;
        int idx = findLatestIndexLE(versions, timestamp);
        if (idx < 0) return null;
        // Traverse backward until we find a visible (non-tombstone, non-expired) version.
        for (int i = idx; i >= 0; i--) {
            VersionedValue v = versions.get(i);
            if (v.value == null) continue; // tombstone
            if (!v.isExpiredAt(timestamp) && v.ts <= timestamp) return v.value;
        }
        return null;
    }

    @Override
    public List<String> scan(int timestamp, String key) {
        Map<String, List<VersionedValue>> fields = store.get(key);
        if (fields == null) return Collections.emptyList();
        List<String> res = new ArrayList<>();
        for (Map.Entry<String, List<VersionedValue>> e : fields.entrySet()) {
            String f = e.getKey();
            String val = get(timestamp, key, f);
            if (val != null) res.add(f + "=" + val);
        }
        return res;
    }

    @Override
    public List<String> scanByPrefix(int timestamp, String key, String prefix) {
        Map<String, List<VersionedValue>> fields = store.get(key);
        if (fields == null) return Collections.emptyList();
        List<String> res = new ArrayList<>();
        for (Map.Entry<String, List<VersionedValue>> e : fields.entrySet()) {
            String f = e.getKey();
            if (!f.startsWith(prefix)) continue;
            String val = get(timestamp, key, f);
            if (val != null) res.add(f + "=" + val);
        }
        return res;
    }

    @Override
    public boolean compareAndSetWithTTL(int timestamp, String key, String field, int expectedValue, int newValue, int ttl) {
        String cur = get(timestamp, key, field);
        if (cur == null) return false;
        try {
            int curInt = Integer.parseInt(cur);
            if (curInt == expectedValue) {
                setWithTTL(timestamp, key, field, String.valueOf(newValue), ttl);
                return true;
            }
        } catch (NumberFormatException e) {
            return false;
        }
        return false;
    }

    // Binary search helper: find right-most index with ts <= target
    private int findLatestIndexLE(List<VersionedValue> versions, int targetTs) {
        int lo = 0, hi = versions.size() - 1, ans = -1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            int mts = versions.get(mid).ts;
            if (mts <= targetTs) {
                ans = mid;
                lo = mid + 1;
            } else {
                hi = mid - 1;
            }
        }
        return ans;
    }
}
