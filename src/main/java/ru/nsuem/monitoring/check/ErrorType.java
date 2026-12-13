package ru.nsuem.monitoring.check;

public enum ErrorType {
    CONNECTION_REFUSED,
    TIMEOUT,
    UNKNOWN_HOST,
    SSL_ERROR,
    HTTP_ERROR,
    STATUS_DOWN,
    INVALID_RESPONSE,
    UNKNOWN_ERROR
}
