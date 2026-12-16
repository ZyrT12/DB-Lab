package ru.study.rental.dto;

import java.util.List;

// DTO справочника: без JPA-сущностей и ленивых коллекций.
public record BranchDirectory(List<BranchCard> branches) {
    public record BranchCard(Long id, String name, String address) {}
}
