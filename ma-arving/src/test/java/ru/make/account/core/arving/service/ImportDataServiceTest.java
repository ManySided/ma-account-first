package ru.make.account.core.arving.service;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.make.account.core.arving.exception.ProcessException;
import ru.make.account.core.arving.service.upload.ImportDataService;
import ru.make.account.core.arving.web.dto.category.CategoryDto;
import ru.make.account.core.arving.web.dto.ticket.TicketFilterDto;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

@RunWith(SpringRunner.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
public class ImportDataServiceTest extends AbstractTestBase {
    @Autowired
    ImportDataService importDataService;

    @Autowired
    AccountService accountService;

    @Autowired
    TicketService ticketService;

    @Autowired
    CategoryService categoryService;

    private static ByteArrayInputStream stream(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }

    private int ticketCount(Long accountId) {
        return ticketService.getTickets(TicketFilterDto.builder()
                .accountId(accountId)
                .from(LocalDate.of(2024, 1, 1))
                .to(LocalDate.of(2024, 12, 31))
                .build()).size();
    }

    @Test
    public void testImportDataSuccess() {
        var accountId = getAccountId("test_import_success");
        categoryService.saveCategory(CategoryDto.builder().name("food").accountId(accountId).build());

        var result = importDataService.importData(accountId, stream(
                "10.10.2024|150,00||Продукты|Комментарий|food|тег\n" +
                "11.10.2024|200,00||Продукты|Комментарий|food|тег\n"
        ));

        assertTrue(result);
        assertEquals(2, ticketCount(accountId));
        assertEquals(0, BigDecimal.valueOf(9650.00).compareTo(accountService.getAccount(accountId).getCurrentSum()));
    }

    @Test
    public void testImportDataRollbackOnError() {
        var accountId = getAccountId("test_import_rollback");
        categoryService.saveCategory(CategoryDto.builder().name("food").accountId(accountId).build());

        // Первая строка успевает сохранить чек, вторая ломает парсинг даты.
        assertThrows(ProcessException.class, () -> importDataService.importData(accountId, stream(
                "10.10.2024|150,00||Продукты|Комментарий|food|тег\n" +
                "не-дата|200,00||Продукты|Комментарий|food|тег\n"
        )));

        assertEquals(0, ticketCount(accountId));
        assertEquals(0, BigDecimal.valueOf(10000.00).compareTo(accountService.getAccount(accountId).getCurrentSum()));
    }
}
