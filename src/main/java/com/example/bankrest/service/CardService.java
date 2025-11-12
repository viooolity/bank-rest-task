package com.example.bankrest.service;

import com.example.bankrest.dto.card.CardDto;
import com.example.bankrest.entity.Card;
import com.example.bankrest.entity.CardStatus;
import com.example.bankrest.entity.User;
import com.example.bankrest.exception.AccessDeniedExceptionCustom;
import com.example.bankrest.exception.CardNotFoundException;
import com.example.bankrest.mapper.CardMapper;
import com.example.bankrest.repository.CardRepository;
import com.example.bankrest.util.MaskingUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CardService {

    private final CardRepository cardRepository;
    private final CardMapper cardMapper;

    public CardDto createCard(CardDto cardDto, User user) {
        Card card = cardMapper.fromDto(cardDto);
        card.setCardNumber(generateCardNumber());
        card.setStatus(CardStatus.ACTIVE);
        card.setUser(user);

        Card savedCard = cardRepository.save(card);
        CardDto dto = cardMapper.toDto(savedCard);
        dto.setCardNumber(MaskingUtil.maskCardNumber(dto.getCardNumber()));
        return dto;
    }

    public List<CardDto> getAllCards() {
        return cardRepository.findAll().stream()
                .map(cardMapper::toDto)
                .peek(dto -> dto.setCardNumber(MaskingUtil.maskCardNumber(dto.getCardNumber())))
                .collect(Collectors.toList());
    }

    public CardDto getCardById(Long id, User user) {
        Card card = cardRepository.findById(id)
                .orElseThrow(() -> new CardNotFoundException(id));

        if (!card.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedExceptionCustom("You cannot access this card");
        }

        CardDto dto = cardMapper.toDto(card);
        dto.setCardNumber(MaskingUtil.maskCardNumber(dto.getCardNumber()));
        return dto;
    }

    public CardDto blockCard(Long id) {
        Card card = cardRepository.findById(id)
                .orElseThrow(() -> new CardNotFoundException(id));
        card.setStatus(CardStatus.BLOCKED);
        cardRepository.save(card);
        return cardMapper.toDto(card);
    }

    public CardDto activateCard(Long id) {
        Card card = cardRepository.findById(id)
                .orElseThrow(() -> new CardNotFoundException(id));
        card.setStatus(CardStatus.ACTIVE);
        cardRepository.save(card);
        return cardMapper.toDto(card);
    }

    public void deleteCard(Long id) {
        if (!cardRepository.existsById(id)) {
            throw new CardNotFoundException(id);
        }
        cardRepository.deleteById(id);
    }

    public void transfer(Long fromCardId, Long toCardId, BigDecimal amount, User user) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Transfer amount must be positive");
        }

        Card fromCard = cardRepository.findById(fromCardId)
                .orElseThrow(() -> new CardNotFoundException(fromCardId));
        Card toCard = cardRepository.findById(toCardId)
                .orElseThrow(() -> new CardNotFoundException(toCardId));

        if (fromCard.getId().equals(toCard.getId())) {
            throw new IllegalArgumentException("Cannot transfer to the same card");
        }

        if (!fromCard.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedExceptionCustom("You can transfer only from your own card");
        }

        if (fromCard.getStatus() != CardStatus.ACTIVE || toCard.getStatus() != CardStatus.ACTIVE) {
            throw new IllegalStateException("Both cards must be active for transfer");
        }

        if (fromCard.getBalance().compareTo(amount) < 0) {
            throw new IllegalArgumentException("Insufficient funds");
        }

        fromCard.setBalance(fromCard.getBalance().subtract(amount));
        toCard.setBalance(toCard.getBalance().add(amount));

        cardRepository.save(fromCard);
        cardRepository.save(toCard);
    }


    public Page<CardDto> getCardsByUser(User user, CardStatus status, Pageable pageable) {
        Page<Card> page = (status != null)
                ? cardRepository.findByUserAndStatus(user, status, pageable)
                : cardRepository.findByUser(user, pageable);

        return page.map(card -> {
            CardDto dto = cardMapper.toDto(card);
            dto.setCardNumber(MaskingUtil.maskCardNumber(dto.getCardNumber()));
            return dto;
        });
    }

    private String generateCardNumber() {
        Random random = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }
}
