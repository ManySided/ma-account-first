package ru.make.account.core.arving.web.dto.report.rq;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.make.account.core.arving.model.TicketDirectionEnum;

import java.time.LocalDate;
import java.util.List;

/**
 * Запрос детальных операций, из которых сложилась конкретная сумма отчёта.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportOperationsRequestDto {
    @NotNull(message = "Поле 'Счёт' должно быть заполнено")
    private Long accountId;
    @NotNull(message = "Поле 'Период с' должно быть заполнено")
    private LocalDate periodBegin;
    @NotNull(message = "Поле 'Период по' должно быть заполнено")
    private LocalDate periodEnd;
    /**
     * Категория, по которой раскрывается сумма. Для операции без категории не заполняется.
     */
    private Long categoryId;
    /**
     * Признак выборки операций без категории.
     */
    private Boolean uncategorized;
    private TicketDirectionEnum ticketDirection;
    /**
     * Теги из основного запроса отчёта; учитывается хотя бы один из них.
     */
    private List<Long> tagIds;
}
