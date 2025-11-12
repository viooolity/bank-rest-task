package com.example.bankrest.controller;

import com.example.bankrest.dto.AuthRequest;
import com.example.bankrest.dto.AuthResponse;
import com.example.bankrest.dto.UserDto;
import com.example.bankrest.entity.Role;
import com.example.bankrest.entity.User;
import com.example.bankrest.repository.UserRepository;
import com.example.bankrest.security.JwtUtil;
import com.example.bankrest.service.CustomUserDetailsService;
import com.example.bankrest.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Аутентификация", description = "Регистрация, вход и получение текущего пользователя")
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    private final AuthenticationManager authenticationManager;
    private final CustomUserDetailsService userDetailsService;
    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserService userService;

    @PostMapping("/register")
    @Operation(summary = "Регистрация нового пользователя",
            description = "Создает нового пользователя с ролью USER, если роли не указаны")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Пользователь успешно зарегистрирован"),
            @ApiResponse(responseCode = "400", description = "Email уже используется")
    })
    public ResponseEntity<?> registerUser(@Parameter(description = "Данные нового пользователя") @RequestBody UserDto userDto) {
        logger.info("Попытка регистрации пользователя с email={}", userDto.getEmail());

        if (userRepository.findByEmail(userDto.getEmail()).isPresent()) {
            logger.warn("Email {} уже зарегистрирован", userDto.getEmail());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Email already registered"));
        }

        if (userDto.getRoles() == null || userDto.getRoles().isEmpty()) {
            userDto.setRoles(Collections.singleton(Role.USER));
        }

        UserDto created = userService.createUser(userDto);
        logger.info("Пользователь зарегистрирован с ID={}", created.getId());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of(
                        "message", "User registered successfully",
                        "user", created
                ));
    }

    @PostMapping("/login")
    @Operation(summary = "Авторизация пользователя",
            description = "Возвращает JWT-токен при успешном входе")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Успешная авторизация"),
            @ApiResponse(responseCode = "401", description = "Неверный email или пароль")
    })
    public ResponseEntity<AuthResponse> login(@Parameter(description = "Данные для входа") @RequestBody AuthRequest request) {
        String email = request.getEmail();
        String password = request.getPassword();
        logger.info("Попытка входа пользователя с email={}", email);

        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, password)
            );
            SecurityContextHolder.getContext().setAuthentication(authentication);

            UserDetails userDetails = userDetailsService.loadUserByUsername(email);
            String jwt = jwtUtil.generateToken(userDetails.getUsername());
            logger.info("Пользователь {} успешно авторизован", email);

            return ResponseEntity.ok(new AuthResponse(jwt));
        } catch (BadCredentialsException ex) {
            logger.warn("Неудачная попытка входа для email={}", email);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(null);
        }
    }

    @GetMapping("/me")
    @Operation(summary = "Получить данные текущего пользователя",
            description = "Возвращает информацию о пользователе на основе JWT токена",
            security = {@SecurityRequirement(name = "bearerAuth")})
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Пользователь найден"),
            @ApiResponse(responseCode = "404", description = "Пользователь не найден")
    })
    public ResponseEntity<?> getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName();
        logger.info("Запрос текущего пользователя с email={}", email);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> {
                    logger.error("Пользователь с email={} не найден", email);
                    return new RuntimeException("User not found");
                });

        UserDto userDto = userService.getUserById(user.getId());
        return ResponseEntity.ok(userDto);
    }
}
