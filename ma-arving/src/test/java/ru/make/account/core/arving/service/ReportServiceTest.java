package ru.make.account.core.arving.service;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.make.account.core.arving.exception.ProcessException;
import ru.make.account.core.arving.model.Category;
import ru.make.account.core.arving.model.TicketDirectionEnum;
import ru.make.account.core.arving.repository.CategoryRepository;
import ru.make.account.core.arving.web.dto.category.CategoryDto;
import ru.make.account.core.arving.web.dto.operation.OperationDto;
import ru.make.account.core.arving.web.dto.operation.OperationTagDto;
import ru.make.account.core.arving.web.dto.report.ReportDiscreteness;
import ru.make.account.core.arving.web.dto.report.rq.ReportRequestDto;
import ru.make.account.core.arving.web.dto.report.rs.ReportResponseDto;
import ru.make.account.core.arving.web.dto.report.rs.ReportRowDto;
import ru.make.account.core.arving.web.dto.ticket.TicketDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assert.assertThrows;

@RunWith(SpringRunner.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
public class ReportServiceTest extends AbstractTestBase {
    @Autowired
    ReportService reportService;

    @Autowired
    TicketService ticketService;

    @Autowired
    OperationTagService operationTagService;

    @Autowired
    CategoryRepository categoryRepository;

    @Test
    public void testBuildReportByMonthsSuccess() {
        // подготовка: два расхода в мае и доход в июне
        createTicket(LocalDate.of(2030, 5, 10), TicketDirectionEnum.EXPENDITURE,
                operation("отчётный хлеб", "36.36", getCategoryProductsId(), "report-food"));
        createTicket(LocalDate.of(2030, 5, 20), TicketDirectionEnum.EXPENDITURE,
                operation("отчётный автобус", "37.00", getCategoryTransportId()));
        createTicket(LocalDate.of(2030, 6, 15), TicketDirectionEnum.INCOME,
                operation("отчётная зарплата", "1000.00", getCategoryProductsId()));

        // выполнение
        var response = reportService.buildReport(ReportRequestDto.builder()
                .accountId(getAccountId())
                .discreteness(ReportDiscreteness.MONTH)
                .periodBegin(LocalDate.of(2030, 5, 1))
                .periodEnd(LocalDate.of(2030, 6, 30))
                .build());

        // проверка
        assertThat(response.getRequest()).isNotNull();
        assertThat(response.getCellTotals()).hasSize(2);
        assertThat(response.getCellTotals().get(0).getTotalAmount()).isEqualByComparingTo("73.36");
        assertThat(response.getCellTotals().get(1).getTotalAmount()).isEqualByComparingTo("1000.00");

        var productsRow = findRow(response, getCategoryProductsId());
        assertThat(productsRow.getRowTotal()).isEqualByComparingTo("1036.36");
        var mayCell = productsRow.getCells().get(0);
        assertThat(mayCell.getTotalSum()).isEqualByComparingTo("36.36");
        assertThat(mayCell.getSums()).hasSize(1);
        assertThat(mayCell.getSums().get(0).getTags()).hasSize(1);
        assertThat(mayCell.getSums().get(0).getTags().get(0).getName()).isEqualTo("report-food");

        var transportRow = findRow(response, getCategoryTransportId());
        assertThat(transportRow.getRowTotal()).isEqualByComparingTo("37.00");
    }

    @Test
    public void testBuildReportWithDirectionFilterSuccess() {
        // подготовка
        createTicket(LocalDate.of(2031, 2, 10), TicketDirectionEnum.INCOME,
                operation("отчётный доход", "500.00", getCategoryProductsId()));
        createTicket(LocalDate.of(2031, 2, 11), TicketDirectionEnum.EXPENDITURE,
                operation("отчётный расход", "37.00", getCategoryTransportId()));

        // выполнение
        var response = reportService.buildReport(ReportRequestDto.builder()
                .accountId(getAccountId())
                .discreteness(ReportDiscreteness.MONTH)
                .ticketDirection(TicketDirectionEnum.INCOME)
                .periodBegin(LocalDate.of(2031, 2, 1))
                .periodEnd(LocalDate.of(2031, 2, 28))
                .build());

        // проверка: расходный чек не попал в отчёт
        assertThat(response.getCellTotals()).hasSize(1);
        assertThat(response.getCellTotals().get(0).getTotalAmount()).isEqualByComparingTo("500.00");
        assertThat(findRow(response, getCategoryProductsId()).getRowTotal()).isEqualByComparingTo("500.00");
        assertThat(findRow(response, getCategoryTransportId()).getRowTotal()).isEqualByComparingTo("0.00");
    }

    @Test
    public void testBuildReportWithCategoryAndSubCategoryFilterSuccess() {
        // подготовка: подкатегория + операции на родителе, подкатегории и другой категории
        var subCategoryId = createSubCategory("отчётная подкатегория", getCategoryProductsId());
        createTicket(LocalDate.of(2032, 1, 10), TicketDirectionEnum.EXPENDITURE,
                operation("родитель", "10.00", getCategoryProductsId()),
                operation("подкатегория", "50.00", subCategoryId),
                operation("другая категория", "25.00", getCategoryTransportId()));

        // выполнение: выбранная верхняя категория включает подкатегорию
        var parentResponse = reportService.buildReport(ReportRequestDto.builder()
                .accountId(getAccountId())
                .discreteness(ReportDiscreteness.MONTH)
                .periodBegin(LocalDate.of(2032, 1, 1))
                .periodEnd(LocalDate.of(2032, 1, 31))
                .categoryIds(List.of(getCategoryProductsId()))
                .build());

        // проверка
        assertThat(parentResponse.getRows()).hasSize(1);
        var parentRow = parentResponse.getRows().get(0);
        assertThat(parentRow.getRowTitle().getCategory().getId()).isEqualTo(getCategoryProductsId());
        assertThat(parentRow.getRowTitle().getSubCategories()).hasSize(1);
        assertThat(parentRow.getRowTotal()).isEqualByComparingTo("60.00");
        assertThat(parentRow.getCells().get(0).getSums()).hasSize(2);

        // выполнение: выбранная подкатегория не включает операции на родителе
        var subCategoryResponse = reportService.buildReport(ReportRequestDto.builder()
                .accountId(getAccountId())
                .discreteness(ReportDiscreteness.MONTH)
                .periodBegin(LocalDate.of(2032, 1, 1))
                .periodEnd(LocalDate.of(2032, 1, 31))
                .categoryIds(List.of(subCategoryId))
                .build());

        // проверка
        assertThat(subCategoryResponse.getRows()).hasSize(1);
        var subCategoryRow = subCategoryResponse.getRows().get(0);
        assertThat(subCategoryRow.getRowTitle().getCategory().getId()).isEqualTo(getCategoryProductsId());
        assertThat(subCategoryRow.getRowTitle().getSubCategories()).hasSize(1);
        assertThat(subCategoryRow.getRowTotal()).isEqualByComparingTo("50.00");
        assertThat(subCategoryRow.getCells().get(0).getSums()).hasSize(1);
        assertThat(subCategoryRow.getCells().get(0).getSums().get(0).getId()).isEqualTo(subCategoryId);
    }

    @Test
    public void testBuildReportWithTagFilterSuccess() {
        // подготовка
        createTicket(LocalDate.of(2033, 4, 5), TicketDirectionEnum.EXPENDITURE,
                operation("с тегом", "100.00", getCategoryProductsId(), "report-tag-a"),
                operation("с другим тегом", "200.00", getCategoryProductsId(), "report-tag-b"));
        var tagA = operationTagService.getTagByName(getAccountId(), "report-tag-a");
        assertThat(tagA).isNotNull();

        // выполнение
        var response = reportService.buildReport(ReportRequestDto.builder()
                .accountId(getAccountId())
                .discreteness(ReportDiscreteness.MONTH)
                .periodBegin(LocalDate.of(2033, 4, 1))
                .periodEnd(LocalDate.of(2033, 4, 30))
                .tagIds(List.of(tagA.getId()))
                .build());

        // проверка
        assertThat(response.getCellTotals()).hasSize(1);
        assertThat(response.getCellTotals().get(0).getTotalAmount()).isEqualByComparingTo("100.00");
        var productsRow = findRow(response, getCategoryProductsId());
        var cell = productsRow.getCells().get(0);
        assertThat(cell.getTotalSum()).isEqualByComparingTo("100.00");
        assertThat(cell.getSums().get(0).getTags()).hasSize(1);
        assertThat(cell.getSums().get(0).getTags().get(0).getName()).isEqualTo("report-tag-a");
    }

    @Test
    public void testBuildReportIncludesPeriodBoundaries() {
        // подготовка: операции ровно на границах периода и за его пределами
        createTicket(LocalDate.of(2036, 3, 1), TicketDirectionEnum.EXPENDITURE,
                operation("граница начала", "10.00", getCategoryProductsId()));
        createTicket(LocalDate.of(2036, 3, 2), TicketDirectionEnum.EXPENDITURE,
                operation("середина периода", "20.00", getCategoryProductsId()));
        createTicket(LocalDate.of(2036, 3, 3), TicketDirectionEnum.EXPENDITURE,
                operation("граница конца", "30.00", getCategoryProductsId()));
        createTicket(LocalDate.of(2036, 2, 28), TicketDirectionEnum.EXPENDITURE,
                operation("до периода", "40.00", getCategoryProductsId()));
        createTicket(LocalDate.of(2036, 3, 4), TicketDirectionEnum.EXPENDITURE,
                operation("после периода", "50.00", getCategoryProductsId()));

        // выполнение
        var response = reportService.buildReport(ReportRequestDto.builder()
                .accountId(getAccountId())
                .discreteness(ReportDiscreteness.DAY)
                .periodBegin(LocalDate.of(2036, 3, 1))
                .periodEnd(LocalDate.of(2036, 3, 3))
                .build());

        // проверка: границы включены, операции вне периода не попали
        assertThat(response.getCellTotals()).hasSize(3);
        assertThat(response.getCellTotals().get(0).getTotalAmount()).isEqualByComparingTo("10.00");
        assertThat(response.getCellTotals().get(1).getTotalAmount()).isEqualByComparingTo("20.00");
        assertThat(response.getCellTotals().get(2).getTotalAmount()).isEqualByComparingTo("30.00");
        assertThat(findRow(response, getCategoryProductsId()).getRowTotal())
                .isEqualByComparingTo("60.00");
    }

    @Test
    public void testBuildReportAccessDenied() {
        // подготовка: счёт создан текущим пользователем, затем подменяем пользователя
        var accountId = getAccountId();
        Mockito.when(securityHandler.getUserId())
                .thenReturn(UUID.fromString("00000000-0000-0000-0000-000000000001"));

        // выполнение и проверка
        assertThrows(ProcessException.class, () -> reportService.buildReport(ReportRequestDto.builder()
                .accountId(accountId)
                .discreteness(ReportDiscreteness.DAY)
                .periodBegin(LocalDate.of(2034, 1, 1))
                .periodEnd(LocalDate.of(2034, 1, 31))
                .build()));
    }

    @Test
    public void testBuildReportInvalidPeriod() {
        assertThrows(ProcessException.class, () -> reportService.buildReport(ReportRequestDto.builder()
                .accountId(getAccountId())
                .discreteness(ReportDiscreteness.DAY)
                .periodBegin(LocalDate.of(2035, 2, 1))
                .periodEnd(LocalDate.of(2035, 1, 1))
                .build()));
    }

    private void createTicket(LocalDate date, TicketDirectionEnum direction, OperationDto... operations) {
        ticketService.saveTicket(TicketDto.builder()
                .ticketDirection(direction)
                .date(date)
                .accountId(getAccountId())
                .operations(Arrays.asList(operations))
                .build());
    }

    private OperationDto operation(String name, String sum, Long categoryId, String... tags) {
        var tagDtos = Arrays.stream(tags)
                .map(tag -> OperationTagDto.builder().name(tag).build())
                .toList();
        return OperationDto.builder()
                .name(name)
                .sum(new BigDecimal(sum))
                .category(CategoryDto.builder().id(categoryId).build())
                .tags(tagDtos)
                .build();
    }

    private Long createSubCategory(String name, Long parentId) {
        var category = new Category();
        category.setName(name);
        category.setAccountId(getAccountId());
        category.setParent(parentId);
        category.setStuffFlag(Boolean.FALSE);
        category.setFlagActivity(Boolean.TRUE);
        category.setRelevant(Boolean.TRUE);
        return categoryRepository.save(category).getId();
    }

    private ReportRowDto findRow(ReportResponseDto response, Long categoryId) {
        return response.getRows().stream()
                .filter(row -> row.getRowTitle().getCategory().getId().equals(categoryId))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Строка отчёта не найдена для категории " + categoryId));
    }
}
