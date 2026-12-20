package ru.nsuem.monitoring.check;

public enum ErrorType {
    CONNECTION_REFUSED("Соединение отклонено"),
    TIMEOUT("Тайм-аут ответа"),
    UNKNOWN_HOST("Узел не найден"),
    SSL_ERROR("Ошибка SSL"),
    HTTP_ERROR("HTTP-ошибка"),
    STATUS_DOWN("Сервис вернул статус DOWN"),
    INVALID_RESPONSE("Некорректный ответ"),
    UNKNOWN_ERROR("Неизвестная ошибка");

    private final String title;

    ErrorType(String title) {
        this.title = title;
    }

    public String title() {
        return title;
    }
}
