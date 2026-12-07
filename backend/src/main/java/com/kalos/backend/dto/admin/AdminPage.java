// AdminPage.java
package com.kalos.backend.dto.admin;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/** Enveloppe de pagination stable (la sérialisation directe de Page n'est pas garantie entre versions). */
public record AdminPage<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <E, T> AdminPage<T> from(Page<E> source, Function<E, T> mapper) {
        return new AdminPage<>(source.getContent().stream().map(mapper).toList(),
            source.getNumber(), source.getSize(), source.getTotalElements(), source.getTotalPages());
    }
}