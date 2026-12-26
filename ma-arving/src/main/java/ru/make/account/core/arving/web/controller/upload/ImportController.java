package ru.make.account.core.arving.web.controller.upload;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ru.make.account.core.arving.service.upload.ImportDataService;
import ru.make.account.core.arving.web.dto.upload.UploadCsvResponseDto;

import java.io.IOException;

@RestController
@CrossOrigin
@RequestMapping("/api/service/upload")
@RequiredArgsConstructor
@Slf4j
public class ImportController {
    private final ImportDataService importDataService;

    @PostMapping("prepareDataModel")
    public ResponseEntity<UploadCsvResponseDto> prepareDataModel(@RequestParam Long accountId,
                                                                  @RequestParam MultipartFile file) {
        UploadCsvResponseDto result;
        if (file.isEmpty())
            result = UploadCsvResponseDto.builder()
                    .statusLoad(Boolean.FALSE)
                    .errorText("Отсутствует файл")
                    .build();
        else try (var inputStream = file.getInputStream()) {
            result = importDataService.prepareModel(accountId, inputStream);
        } catch (IOException e) {
            // Внутренние детали (пути, имена файлов) остаются в логах.
            log.error("Ошибка чтения файла импорта для счёта [{}]", accountId, e);
            result = UploadCsvResponseDto.builder()
                    .statusLoad(Boolean.FALSE)
                    .errorText("Ошибка чтения файла")
                    .accountId(accountId)
                    .build();
        }
        return ResponseEntity.ok(result);
    }

    @PostMapping("importDataModel")
    public ResponseEntity<Boolean> importDataModel(@RequestBody @Valid UploadCsvResponseDto request) {
        var result = importDataService.saveModel(request);
        return ResponseEntity.ok(result);
    }
}
