package com.example.inmemdb;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        Database db = new InMemoryDatabase();

        // Basic writes
        db.set(1, "user:1", "name", "Alice");
        db.set(2, "user:1", "age", "30");
        db.set(3, "user:1", "age", "31");

        // Look-back: at timestamp 2 age == 30
        System.out.println("age@2=" + db.get(2, "user:1", "age"));
        System.out.println("age@3=" + db.get(3, "user:1", "age"));

        // Scan
        List<String> scan = db.scan(3, "user:1");
        System.out.println("scan@3: " + scan);

        // TTL example
        db.setWithTTL(10, "session:abcd", "status", "active", 5); // expires at 15
        System.out.println("session@12: " + db.get(12, "session:abcd", "status"));
        System.out.println("session@16: " + db.get(16, "session:abcd", "status"));

        // CAS with TTL
        db.set(20, "counter:1", "count", "100");
        boolean casOk = db.compareAndSetWithTTL(21, "counter:1", "count", 100, 200, 10);
        System.out.println("CAS with TTL applied: " + casOk + ", value@21=" + db.get(21, "counter:1", "count"));

        // compareAndDelete
        db.set(30, "k1", "f1", "5");
        boolean del = db.compareAndDelete(31, "k1", "f1", 5);
        System.out.println("deleted: " + del + ", get@31=" + db.get(31, "k1", "f1"));

        // scanByPrefix
        db.set(40, "pkey", "user:100", "u100");
        db.set(41, "pkey", "user:101", "u101");
        db.set(42, "pkey", "admin:1", "a1");
        System.out.println("scanByPrefix user: " + db.scanByPrefix(45, "pkey", "user:"));

        System.out.println("Demo complete.");
    }
}
