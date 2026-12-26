package ru.make.account.core.arving.web.dto.account;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.make.account.core.arving.web.dto.currency.CurrencyDto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountDto {
    private Long id;
    @NotBlank(message = "Поле 'Название счёта' должно быть заполнен")
    @Size(max = 4096, message = "Поле 'Название счёта' слишком длинное")
    private String name;
    @Size(max = 4096, message = "Поле 'Комментарий' слишком длинное")
    private String comment;
    @NotNull(message = "Поле 'Начальная сумма' должно быть заполнен")
    @Min(value = 0, message = "Поле 'Начальная сумма' должно быть больше нуля")
    @Digits(integer = 7, fraction = 2, message = "Поле 'Начальная сумма' имеет недопустимый формат")
    private BigDecimal startSum;
    @DecimalMin(value = "0.00", message = "Поле 'Текущая сумма' не может быть отрицательной")
    @Digits(integer = 7, fraction = 2, message = "Поле 'Текущая сумма' имеет недопустимый формат")
    private BigDecimal currentSum;
    @NotNull(message = "Поле 'Валюта счёта' должно быть заполнен")
    private CurrencyDto currency;
    private LocalDateTime created;
    private Boolean actual;
}
