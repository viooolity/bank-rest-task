package com.example.bankrest.controller;

import com.example.bankrest.dto.UserDto;
import com.example.bankrest.entity.Role;
import com.example.bankrest.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Пользователи", description = "Операции с пользователями")
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private static final Logger logger = LoggerFactory.getLogger(UserController.class);

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "Создать пользователя", description = "Доступно только для администратора")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<UserDto> createUser(@RequestBody UserDto userDto) {
        logger.info("Администратор создаёт пользователя с email={}", userDto.getEmail());
        UserDto createdUser = userService.createUser(userDto);
        logger.info("Пользователь создан с ID={}", createdUser.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(createdUser);
    }

    @Operation(summary = "Получить пользователя по ID", description = "Доступно для администратора и пользователя")
    @PreAuthorize("hasAnyRole('ADMIN','USER')")
    @GetMapping("/{id}")
    public ResponseEntity<UserDto> getUserById(@PathVariable Long id) {
        logger.info("Запрос пользователя с ID={}", id);
        UserDto user = userService.getUserById(id);
        return ResponseEntity.ok(user);
    }

    @Operation(summary = "Получить список всех пользователей", description = "Доступно только для администратора")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<List<UserDto>> getAllUsers() {
        logger.info("Запрос всех пользователей");
        List<UserDto> users = userService.getAllUsers();
        return ResponseEntity.ok(users);
    }

    @Operation(summary = "Обновить данные пользователя", description = "Доступно для администратора и пользователя")
    @PreAuthorize("hasAnyRole('ADMIN','USER')")
    @PutMapping("/{id}")
    public ResponseEntity<UserDto> updateUser(
            @PathVariable Long id,
            @RequestBody UserDto userDto
    ) {
        logger.info("Обновление пользователя с ID={}", id);
        UserDto updatedUser = userService.updateUser(id, userDto);
        logger.info("Пользователь с ID={} успешно обновлён", id);
        return ResponseEntity.ok(updatedUser);
    }

    @Operation(summary = "Удалить пользователя", description = "Доступно только для администратора")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        logger.info("Удаление пользователя с ID={}", id);
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Добавить роль пользователю", description = "Доступно только для администратора")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{id}/roles")
    public ResponseEntity<UserDto> addRoleToUser(
            @PathVariable Long id,
            @Parameter(description = "Роль для добавления") @RequestParam Role role
    ) {
        logger.info("Добавление роли {} пользователю с ID={}", role, id);
        UserDto user = userService.addRoleToUser(id, role);
        return ResponseEntity.ok(user);
    }

    @Operation(summary = "Удалить роль у пользователя", description = "Доступно только для администратора")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}/roles")
    public ResponseEntity<UserDto> removeRoleFromUser(
            @PathVariable Long id,
            @Parameter(description = "Роль для удаления") @RequestParam Role role
    ) {
        logger.info("Удаление роли {} у пользователя с ID={}", role, id);
        UserDto user = userService.removeRoleFromUser(id, role);
        return ResponseEntity.ok(user);
    }
}
