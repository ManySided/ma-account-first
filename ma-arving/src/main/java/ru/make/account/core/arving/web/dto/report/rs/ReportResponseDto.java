package ru.make.account.core.arving.web.dto.report.rs;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.make.account.core.arving.web.dto.report.rq.ReportRequestDto;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportResponseDto {
    private ReportRequestDto request;
    private List<ReportRowDto> rows;
    // итоги столбцов
    private List<ReportCellTotalDto> cellTotals;
}
