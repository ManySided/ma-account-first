package ru.make.account.core.arving.web.dto.operation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OperationTagDto {
    private Long id;
    @NotBlank(message = "Поле 'Название тега' должно быть заполнен")
    @Size(max = 4096, message = "Поле 'Название тега' слишком длинное")
    private String name;
    @Size(max = 64, message = "Поле 'Цвет тега' слишком длинный")
    private String color;
    @Size(max = 64, message = "Поле 'Знак тега' слишком длинный")
    private String sign;
    private Long accountId;
}
