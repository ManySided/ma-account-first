package ru.make.account.core.arving.web.dto.report.rs;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.make.account.core.arving.web.dto.report.rq.ReportOperationsRequestDto;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportOperationsResponseDto {
    private ReportOperationsRequestDto request;
    private String categoryName;
    private BigDecimal totalSum;
    private BigDecimal incomeSum;
    private BigDecimal expenseSum;
    private List<ReportOperationDto> operations;
}
