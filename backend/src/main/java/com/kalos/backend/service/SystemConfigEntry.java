package com.kalos.backend.service;

import java.time.Instant;

/** Valeur brute d'un paramètre (texte tel que stocké) et sa dernière date de modification. */
public record SystemConfigEntry(String key, String value, Instant updatedAt) {
}