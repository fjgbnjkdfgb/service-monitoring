package ru.nsuem.monitoring.service;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ServiceRequest(
        @NotBlank(message = "Название не должно быть пустым")
        @Size(max = 100, message = "Название должно быть длиной до 100 символов")
        String name,
        @NotBlank(message = "URL не должен быть пустым")
        @Size(max = 500, message = "URL должен быть длиной до 500 символов")
        String url,
        @Size(max = 500, message = "Описание должно быть длиной до 500 символов")
        String description,
        Boolean enabled
) {
}
