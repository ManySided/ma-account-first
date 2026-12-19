package ru.make.account.core.arving.web.dto.report.rq;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.make.account.core.arving.model.TicketDirectionEnum;
import ru.make.account.core.arving.web.dto.report.ReportDiscreteness;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportRequestDto {
    @NotNull(message = "Поле 'Счёт' должно быть заполнено")
    private Long accountId;
    @NotNull(message = "Поле 'Дискретность отчёта' должно быть заполнено")
    private ReportDiscreteness discreteness;
    /**
     * Необязательный фильтр: null — доходы и расходы вместе.
     */
    private TicketDirectionEnum ticketDirection;
    @NotNull(message = "Поле 'Период с' должно быть заполнено")
    private LocalDate periodBegin;
    @NotNull(message = "Поле 'Период по' должно быть заполнено")
    private LocalDate periodEnd;
    private List<Long> categoryIds;
    private List<Long> tagIds;
}
