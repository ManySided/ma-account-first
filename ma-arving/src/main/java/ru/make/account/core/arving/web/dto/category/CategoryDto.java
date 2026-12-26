package ru.make.account.core.arving.web.dto.category;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryDto {
    private Long id;
    @NotBlank(message = "Поле 'Название категории' должно быть заполнен")
    @Size(max = 4096, message = "Поле 'Название категории' слишком длинное")
    private String name;
    private Long parent;
    @NotNull(message = "Поле 'Счёт категории' должно быть заполнен")
    private Long accountId;
    private Boolean stuffFlag;
    private Boolean relevant;
    @Valid
    private List<CategoryDto> subCategories;
}
