package ru.make.account.core.arving.web.dto.report.rs;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportCellTotalDto {
    Long order;
    LocalDate start;
    LocalDate end;
    BigDecimal totalAmount;
    BigDecimal incomeAmount;
    BigDecimal expenseAmount;
}
