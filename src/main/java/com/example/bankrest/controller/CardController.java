package com.example.bankrest.controller;

import com.example.bankrest.dto.card.CardDto;
import com.example.bankrest.entity.CardStatus;
import com.example.bankrest.entity.User;
import com.example.bankrest.service.CardService;
import com.example.bankrest.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/cards")
@Tag(name = "Карты", description = "Операции с банковскими картами")
@SecurityRequirement(name = "bearerAuth")
public class CardController {

    private static final Logger logger = LoggerFactory.getLogger(CardController.class);

    private final CardService cardService;
    private final UserService userService;

    public CardController(CardService cardService, UserService userService) {
        this.cardService = cardService;
        this.userService = userService;
    }

    @Operation(summary = "Создать карту пользователю", description = "Доступно только для администратора")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Карта успешно создана"),
            @ApiResponse(responseCode = "404", description = "Пользователь не найден")
    })
    @PreAuthorize("hasRole('ADMIN')") // для создания карты
    @PostMapping
    public ResponseEntity<CardDto> createCard(@RequestBody CardDto cardDto, @RequestParam Long userId) {
        logger.info("Администратор создаёт карту для пользователя с ID={}", userId);
        User user = userService.getUserEntityById(userId);
        CardDto createdCard = cardService.createCard(cardDto, user);
        logger.info("Карта создана с ID={}", createdCard.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(createdCard);
    }


    @Operation(summary = "Получить список всех карт (админ)", description = "Пагинация и фильтрация по статусу")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<Page<CardDto>> getAllCards(
            Pageable pageable,
            @Parameter(description = "Фильтр по статусу карты")
            @RequestParam(required = false) CardStatus status
    ) {
        logger.info("Администратор запрашивает все карты с фильтром status={}", status);
        Page<CardDto> cards = cardService.getCardsByUser(null, status, pageable);
        return ResponseEntity.ok(cards);
    }

    @Operation(summary = "Заблокировать карту", description = "Администратор блокирует карту")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}/block")
    public ResponseEntity<CardDto> blockCard(@PathVariable Long id) {
        logger.info("Администратор блокирует карту с ID {}", id);
        CardDto blockedCard = cardService.blockCard(id);
        return ResponseEntity.ok(blockedCard);
    }

    @Operation(summary = "Активировать карту", description = "Администратор активирует карту")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}/activate")
    public ResponseEntity<CardDto> activateCard(@PathVariable Long id) {
        logger.info("Администратор активирует карту с ID {}", id);
        CardDto activatedCard = cardService.activateCard(id);
        return ResponseEntity.ok(activatedCard);
    }

    @Operation(summary = "Удалить карту", description = "Удаление карты администратором")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCard(@PathVariable Long id) {
        logger.info("Администратор удаляет карту с ID {}", id);
        cardService.deleteCard(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Получить свои карты", description = "Возвращает все карты текущего пользователя")
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/my")
    public ResponseEntity<Page<CardDto>> getMyCards(
            Authentication authentication,
            @RequestParam(required = false) CardStatus status,
            Pageable pageable
    ) {
        String email = authentication.getName();
        logger.info("Пользователь {} запрашивает свои карты с фильтром status={}", email, status);
        User user = userService.getUserByEmailOrThrow(email); // корректный метод
        Page<CardDto> cards = cardService.getCardsByUser(user, status, pageable);
        return ResponseEntity.ok(cards);
    }

    @Operation(summary = "Получить карту по ID", description = "Проверяется, принадлежит ли карта пользователю")
    @PreAuthorize("hasAnyRole('ADMIN','USER')")
    @GetMapping("/{id}")
    public ResponseEntity<CardDto> getCardById(
            @PathVariable Long id,
            Authentication authentication
    ) {
        String email = authentication.getName();
        logger.info("Пользователь {} запрашивает карту с ID {}", email, id);
        User user = userService.getUserByEmailOrThrow(email);
        CardDto cardDto = cardService.getCardById(id, user);
        return ResponseEntity.ok(cardDto);
    }

    @Operation(summary = "Перевод между своими картами", description = "Пользователь может переводить средства между своими активными картами")
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/transfer")
    public ResponseEntity<Void> transfer(
            @RequestParam Long fromCardId,
            @RequestParam Long toCardId,
            @RequestParam BigDecimal amount,
            Authentication authentication
    ) {
        String email = authentication.getName();
        logger.info("Пользователь {} переводит {} с карты {} на карту {}", email, amount, fromCardId, toCardId);
        User user = userService.getUserByEmailOrThrow(email);
        cardService.transfer(fromCardId, toCardId, amount, user);
        return ResponseEntity.ok().build();
    }
}
