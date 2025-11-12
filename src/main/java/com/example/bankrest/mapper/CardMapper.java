package com.example.bankrest.mapper;

import com.example.bankrest.dto.card.CardDto;
import com.example.bankrest.entity.Card;
import org.springframework.stereotype.Component;

@Component
public class CardMapper {

    public CardDto toDto(Card card) {
        return CardDto.builder()
                .id(card.getId())
                .cardNumber(card.getCardNumber())
                .owner(card.getOwner())
                .expiryDate(card.getExpiryDate())
                .status(card.getStatus())
                .balance(card.getBalance())
                .build();
    }

    public Card fromDto(CardDto dto) {
        Card card = new Card();
        card.setCardNumber(dto.getCardNumber());
        card.setOwner(dto.getOwner());
        card.setExpiryDate(dto.getExpiryDate());
        card.setStatus(dto.getStatus());
        card.setBalance(dto.getBalance());
        return card;
    }
}
