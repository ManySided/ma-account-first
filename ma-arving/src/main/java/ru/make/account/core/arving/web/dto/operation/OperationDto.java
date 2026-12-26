package ru.make.account.core.arving.web.dto.operation;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.make.account.core.arving.web.dto.category.CategoryDto;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OperationDto {
    private Long id;
    @NotNull(message = "Поле 'Сумма операции' должно быть заполнен")
    @DecimalMin(value = "0.00", message = "Поле 'Сумма операции' не может быть отрицательной")
    @Digits(integer = 7, fraction = 2, message = "Поле 'Сумма операции' имеет недопустимый формат")
    private BigDecimal sum;
    @NotBlank(message = "Поле 'Название операции' должно быть заполнен")
    @Size(max = 4096, message = "Поле 'Название операции' слишком длинное")
    private String name;
    @Size(max = 4096, message = "Поле 'Комментарий' слишком длинный")
    private String comment;
    @Valid
    private CategoryDto category;
    private Long purchaseId;
    private Long ticketId;
    private Boolean isActive;
    private Boolean stuffFlag;
    private Boolean importFlag;
    @Valid
    private List<OperationTagDto> tags;
}
