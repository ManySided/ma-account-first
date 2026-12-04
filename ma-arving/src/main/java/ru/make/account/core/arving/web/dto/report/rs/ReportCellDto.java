package ru.make.account.core.arving.web.dto.report.rs;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportCellDto {
    private Long cellOrder;
    private BigDecimal totalSum;
    private BigDecimal incomeSum;
    private BigDecimal expenseSum;
    private List<ReportCellSumDto> sums;
}
