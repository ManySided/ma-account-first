package ru.make.account.core.arving.web.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.make.account.core.arving.service.ReportService;
import ru.make.account.core.arving.web.dto.report.rq.ReportOperationsRequestDto;
import ru.make.account.core.arving.web.dto.report.rq.ReportRequestDto;
import ru.make.account.core.arving.web.dto.report.rs.ReportOperationsResponseDto;
import ru.make.account.core.arving.web.dto.report.rs.ReportResponseDto;

@RestController
@CrossOrigin
@RequestMapping("/api/service/report")
@RequiredArgsConstructor
public class ReportController {
    private final ReportService reportService;

    /**
     * Формирование отчёта по операциям счёта за период.
     */
    @PostMapping
    public ResponseEntity<ReportResponseDto> buildReport(@RequestBody @Valid ReportRequestDto request) {
        return ResponseEntity.ok(reportService.buildReport(request));
    }

    /**
     * Расшифровка суммы отчёта: отдельные операции за период и категорию.
     */
    @PostMapping("/operations")
    public ResponseEntity<ReportOperationsResponseDto> buildOperations(
            @RequestBody @Valid ReportOperationsRequestDto request) {
        return ResponseEntity.ok(reportService.buildOperations(request));
    }
}
