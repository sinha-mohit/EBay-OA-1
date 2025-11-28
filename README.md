In-Memory Database (Java)

Overview
- Small, easy-to-understand in-memory DB following SOLID principles.
- Supports versioned values, look-back queries, TTL (time-to-live), scans and compare-and-set/delete operations.

Build & Run (macOS / zsh)
- Compile:
```bash
javac -d out src/com/example/inmemdb/*.java
```
- Run demo:
```bash
java -cp out com.example.inmemdb.Main
```

Design notes
- Package: `com.example.inmemdb`.
- `Database` interface defines the public API used for tests and exercises.
- `InMemoryDatabase` provides the implementation. It stores versions per field as an append-only list of `VersionedValue`. Lookups use binary search to be efficient.
- TTLs are stored per version (per field write). When reading at timestamp `t` a version is considered visible if `version.ts <= t` and `t < version.expiry` (if expiry>0), otherwise visible indefinitely.
- Look-back queries are supported by passing the desired timestamp to `get` and `scan`.

Complexity
- set / setWithTTL: O(1) append per write.
- get / scan (per field): O(log n) to find version via binary search where n is number of versions for that field. Scans over all fields in a key are O(m log n) where m is number of fields.
- Space: O(W) where W is number of writes (versions stored). TTLs don't free space in this simple implementation; they only hide values during reads. (Extension: background compaction/remove expired versions.)

Extending for students
- Add concurrency (lock per key or per field) and document trade-offs.
- Add compaction to remove expired tombstones and old versions.
- Add persistence / snapshotting.

Files created
- `src/com/example/inmemdb/Database.java`
- `src/com/example/inmemdb/VersionedValue.java`
- `src/com/example/inmemdb/InMemoryDatabase.java`
- `src/com/example/inmemdb/Main.java`


