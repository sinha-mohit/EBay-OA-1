package com.example.inmemdb;

public class VersionedValue {
    public final int ts; // write timestamp
    public final String value; // null if tombstone (deleted)
    public final int expiryTs; // 0 means no expiry

    public VersionedValue(int ts, String value, int expiryTs) {
        this.ts = ts;
        this.value = value;
        this.expiryTs = expiryTs;
    }

    public boolean isExpiredAt(int queryTs) {
        if (expiryTs <= 0) return false;
        return queryTs >= expiryTs; // expired if queryTs >= expiryTs
    }

    public boolean isVisibleAt(int queryTs) {
        return ts <= queryTs && !isExpiredAt(queryTs) && value != null;
    }
}
