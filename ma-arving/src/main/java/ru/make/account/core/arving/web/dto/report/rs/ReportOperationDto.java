package ru.make.account.core.arving.web.dto.report.rs;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.make.account.core.arving.model.TicketDirectionEnum;
import ru.make.account.core.arving.web.dto.operation.OperationTagDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Отдельная операция в расшифровке суммы отчёта.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportOperationDto {
    private Long id;
    private LocalDate date;
    private String name;
    private String comment;
    private Long categoryId;
    private String categoryName;
    private BigDecimal sum;
    private TicketDirectionEnum ticketDirection;
    private List<OperationTagDto> tags;
}
