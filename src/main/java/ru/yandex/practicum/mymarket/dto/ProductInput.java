package ru.yandex.practicum.mymarket.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProductInput(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 4000) String description,
        @NotBlank @Pattern(regexp = "images/[a-zA-Z0-9_-]+\\.(svg|png|jpg|jpeg|webp)") String imgPath,
        @Min(1) @Max(1_000_000_000) long price
) {
}
