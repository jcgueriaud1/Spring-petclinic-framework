package org.springframework.samples.petclinic.ui;

import java.util.Optional;

/**
 * Helpers to parse navigator view parameters such as {@code "3/new"} or {@code "3/7"}.
 */
public final class ViewParams {

    private ViewParams() {
    }

    public static String[] split(String parameters) {
        if (parameters == null || parameters.trim().isEmpty()) {
            return new String[0];
        }
        return parameters.split("/");
    }

    public static Optional<Integer> intAt(String parameters, int index) {
        String[] parts = split(parameters);
        if (index >= parts.length) {
            return Optional.empty();
        }
        try {
            return Optional.of(Integer.valueOf(parts[index]));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    public static boolean isNewAt(String parameters, int index) {
        String[] parts = split(parameters);
        return index >= parts.length || "new".equals(parts[index]);
    }
}
