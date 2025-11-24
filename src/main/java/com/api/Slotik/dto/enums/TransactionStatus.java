package com.api.Slotik.dto.enums;

public enum TransactionStatus {
    SENT("sent"),
    PROCESSED("processed"),
    CONFIRMED("confirmed"),
    FINALIZED("finalized"),
    FAILED("failed");

    private final String status;

    TransactionStatus(String status) {
        this.status = status;
    }

    public String getStatus() {
        return status;
    }

    public static TransactionStatus fromString(String status) {
        for (TransactionStatus txStatus : TransactionStatus.values()) {
            if (txStatus.status.equals(status)) {
                return txStatus;
            }
        }
        return null;
    }
}
