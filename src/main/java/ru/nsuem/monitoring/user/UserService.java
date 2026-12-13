package ru.nsuem.monitoring.user;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.nsuem.monitoring.common.ConflictException;
import ru.nsuem.monitoring.common.UnauthorizedException;
import ru.nsuem.monitoring.security.JwtService;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new ConflictException("Пользователь с таким логином уже существует");
        }
        User user = userRepository.save(new User(request.username(), passwordEncoder.encode(request.password()), Role.USER));
        return toAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.username())
                .filter(User::isEnabled)
                .orElseThrow(() -> new UnauthorizedException("Неверный логин или пароль"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Неверный логин или пароль");
        }
        return toAuthResponse(user);
    }

    private AuthResponse toAuthResponse(User user) {
        JwtService.GeneratedToken generated = jwtService.generateToken(user);
        return new AuthResponse(generated.token(), user.getUsername(), user.getRole().name(), generated.expiresAt());
    }
}
