package ru.nsuem.monitoring.user;

import java.time.LocalDateTime;

public record AuthResponse(String token, String username, String role, LocalDateTime expiresAt) {
}
