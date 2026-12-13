package ru.nsuem.monitoring.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Логин не должен быть пустым")
        @Size(min = 3, max = 50, message = "Логин должен быть длиной от 3 до 50 символов")
        String username,
        @NotBlank(message = "Пароль не должен быть пустым")
        @Size(min = 6, max = 100, message = "Пароль должен быть длиной от 6 до 100 символов")
        String password
) {
}
