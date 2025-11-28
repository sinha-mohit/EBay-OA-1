package com.example.inmemdb;

import java.util.List;

public interface Database {
    void set(int timestamp, String key, String field, String value);
    boolean compareAndSet(int timestamp, String key, String field, int expectedValue);
    boolean compareAndDelete(int timestamp, String key, String field, int expectedValue);
    String get(int timestamp, String key, String field);
    java.util.List<String> scan(int timestamp, String key);
    java.util.List<String> scanByPrefix(int timestamp, String key, String prefix);
    void setWithTTL(int timestamp, String key, String field, String value, int ttl);
    boolean compareAndSetWithTTL(int timestamp, String key, String field, int expectedValue, int newValue, int ttl);
}
