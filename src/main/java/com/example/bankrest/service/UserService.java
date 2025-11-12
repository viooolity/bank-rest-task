package com.example.bankrest.service;

import com.example.bankrest.dto.UserDto;
import com.example.bankrest.entity.Role;
import com.example.bankrest.entity.User;
import com.example.bankrest.exception.UserNotFoundException;
import com.example.bankrest.mapper.UserMapper;
import com.example.bankrest.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    // Создание пользователя с хешированным паролем
    public UserDto createUser(UserDto userDto) {
        User user = userMapper.fromDto(userDto);

        // Хешируем пароль только если он не пустой
        if (userDto.getPassword() != null && !userDto.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(userDto.getPassword()));
        }

        // Если роли не указаны, ставим USER по умолчанию
        if (user.getRoles() == null || user.getRoles().isEmpty()) {
            user.setRoles(Set.of(Role.USER));
        }

        User savedUser = userRepository.save(user);
        return userMapper.toDto(savedUser); // пароль в DTO будет null
    }

    public List<UserDto> getAllUsers() {
        return userRepository.findAll().stream()
                .map(userMapper::toDto)
                .toList();
    }

    public UserDto getUserById(Long id) {
        User user = getUserEntityById(id);
        return userMapper.toDto(user);
    }

    public User getUserEntityById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
    }

    // Обновление пользователя
    public UserDto updateUser(Long id, UserDto userDto) {
        User user = getUserEntityById(id);

        user.setName(userDto.getName());
        user.setEmail(userDto.getEmail());

        // Хешируем новый пароль только если он указан
        if (userDto.getPassword() != null && !userDto.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(userDto.getPassword()));
        }

        if (userDto.getRoles() != null) {
            user.setRoles(userDto.getRoles());
        }

        User updatedUser = userRepository.save(user);
        return userMapper.toDto(updatedUser);
    }

    public void deleteUser(Long id) {
        User user = getUserEntityById(id);
        userRepository.delete(user);
    }

    public UserDto addRoleToUser(Long userId, Role role) {
        User user = getUserEntityById(userId);
        user.addRole(role);
        userRepository.save(user);
        return userMapper.toDto(user);
    }

    public UserDto removeRoleFromUser(Long userId, Role role) {
        User user = getUserEntityById(userId);
        user.removeRole(role);
        userRepository.save(user);
        return userMapper.toDto(user);
    }

    public User getUserByEmailOrThrow(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException(email));
    }
}
