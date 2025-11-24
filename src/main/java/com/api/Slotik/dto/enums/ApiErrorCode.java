package com.api.Slotik.dto.enums;

public enum ApiErrorCode {
    MISSING_PARAMETERS("MISSING_PARAMETERS"),
    DECRYPTION_FAILED("DECRYPTION_FAILED"),
    ACCESS_DENIED("ACCESS_DENIED"),
    TRANSACTION_EXPIRED("TRANSACTION_EXPIRED"),
    BLOCKHASH_EXPIRED("BLOCKHASH_EXPIRED"),
    INVALID_SIGNATURE("INVALID_SIGNATURE"),
    SEND_FAILED("SEND_FAILED"),
    TRANSACTION_FAILED("TRANSACTION_FAILED"),
    INTERNAL_ERROR("INTERNAL_ERROR"),
    NOT_FOUND("NOT_FOUND");

    private final String code;

    ApiErrorCode(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static ApiErrorCode fromString(String code) {
        for (ApiErrorCode errorCode : ApiErrorCode.values()) {
            if (errorCode.code.equals(code)) {
                return errorCode;
            }
        }
        return null;
    }
}
