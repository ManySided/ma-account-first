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
public class ReportRowDto {
    private ReportRowTitleDto rowTitle;
    private BigDecimal rowTotal;
    private BigDecimal rowIncome;
    private BigDecimal rowExpense;

    private List<ReportCellDto> cells;
}
