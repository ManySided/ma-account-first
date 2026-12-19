package ru.make.account.core.arving.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.make.account.core.arving.exception.ProcessException;
import ru.make.account.core.arving.model.Category;
import ru.make.account.core.arving.model.Operation;
import ru.make.account.core.arving.model.OperationTag;
import ru.make.account.core.arving.model.Ticket;
import ru.make.account.core.arving.model.TicketDirectionEnum;
import ru.make.account.core.arving.repository.CategoryRepository;
import ru.make.account.core.arving.repository.OperationRepository;
import ru.make.account.core.arving.repository.OperationTagRepository;
import ru.make.account.core.arving.repository.TicketRepository;
import ru.make.account.core.arving.web.dto.category.CategoryDto;
import ru.make.account.core.arving.web.dto.operation.OperationTagDto;
import ru.make.account.core.arving.web.dto.report.ReportDiscreteness;
import ru.make.account.core.arving.web.dto.report.rq.ReportOperationsRequestDto;
import ru.make.account.core.arving.web.dto.report.rq.ReportRequestDto;
import ru.make.account.core.arving.web.dto.report.rs.ReportCellDto;
import ru.make.account.core.arving.web.dto.report.rs.ReportCellSumDto;
import ru.make.account.core.arving.web.dto.report.rs.ReportCellTotalDto;
import ru.make.account.core.arving.web.dto.report.rs.ReportOperationDto;
import ru.make.account.core.arving.web.dto.report.rs.ReportOperationsResponseDto;
import ru.make.account.core.arving.web.dto.report.rs.ReportResponseDto;
import ru.make.account.core.arving.web.dto.report.rs.ReportRowDto;
import ru.make.account.core.arving.web.dto.report.rs.ReportRowTitleDto;
import ru.make.account.core.arving.web.mapper.CategoryMapper;
import ru.make.account.core.arving.web.mapper.OperationTagMapper;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Формирует отчёт-сводку: строки — категории, столбцы — периоды выбранной дискретности.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ReportService {
    private static final String UNCATEGORIZED_NAME = "Без категории";

    private final AccountService accountService;

    private final TicketRepository ticketRepository;
    private final OperationRepository operationRepository;
    private final CategoryRepository categoryRepository;
    private final OperationTagRepository operationTagRepository;

    private final CategoryMapper categoryMapper;
    private final OperationTagMapper operationTagMapper;

    public ReportResponseDto buildReport(ReportRequestDto request) {
        log.info("формирование отчёта");
        validateRequest(request);
        accountService.checkAccessToAccount(request.getAccountId());

        var categories = categoryRepository.findByAccountIdOrderByName(request.getAccountId());
        var categoryMap = categories.stream()
                .collect(Collectors.toMap(Category::getId, Function.identity()));

        var requestedCategoryIds = Optional.ofNullable(request.getCategoryIds())
                .orElseGet(Collections::emptyList)
                .stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        var categoryFilterActive = !requestedCategoryIds.isEmpty();
        var includedCategoryIds = resolveIncludedCategoryIds(requestedCategoryIds, categories, categoryMap);
        var rowDefinitions = buildRowDefinitions(categories, categoryMap, includedCategoryIds);

        var requestedTagIds = Optional.ofNullable(request.getTagIds())
                .orElseGet(Collections::emptyList)
                .stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        // Если фильтр по тегам задан, но ни один тег не найден в счёте, отчёт должен быть пустым.
        var tagFilterActive = !requestedTagIds.isEmpty();
        var accountTagIds = operationTagRepository.findAllByAccountId(request.getAccountId()).stream()
                .map(OperationTag::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        var selectedTagIds = requestedTagIds.stream()
                .filter(accountTagIds::contains)
                .collect(Collectors.toSet());

        var periods = buildPeriods(request.getPeriodBegin(), request.getPeriodEnd(), request.getDiscreteness());
        var tickets = findTickets(request);
        var ticketDates = tickets.stream()
                .filter(ticket -> Objects.nonNull(ticket.getId()) && Objects.nonNull(ticket.getDate()))
                .collect(Collectors.toMap(Ticket::getId, Ticket::getDate, (first, second) -> first));
        var ticketDirections = tickets.stream()
                .filter(ticket -> Objects.nonNull(ticket.getId())
                        && Objects.nonNull(ticket.getTicketDirection()))
                .collect(Collectors.toMap(Ticket::getId, Ticket::getTicketDirection, (first, second) -> first));
        var operations = findOperations(tickets).stream()
                .filter(operation -> isOperationBelongsToReport(operation, categoryFilterActive, includedCategoryIds))
                .filter(operation -> isOperationContainsTags(operation, tagFilterActive, selectedTagIds))
                .toList();

        var aggregations = aggregateOperations(operations, ticketDates, ticketDirections, periods, categoryMap);
        if (!categoryFilterActive && aggregations.containsKey(null))
            rowDefinitions.add(createUncategorizedRowDefinition());

        var rows = buildRows(rowDefinitions, aggregations, periods);
        var cellTotals = buildCellTotals(rows, periods);

        log.info("отчёт сформирован: строк [{}], периодов [{}], операций [{}]",
                rows.size(), periods.size(), operations.size());
        return ReportResponseDto.builder()
                .request(request)
                .rows(rows)
                .cellTotals(cellTotals)
                .build();
    }

    /**
     * Расшифровка конкретной суммы отчёта: операции выбранной категории за период ячейки.
     */
    public ReportOperationsResponseDto buildOperations(ReportOperationsRequestDto request) {
        log.info("формирование расшифровки суммы отчёта");
        validateOperationsRequest(request);
        accountService.checkAccessToAccount(request.getAccountId());

        var categories = categoryRepository.findByAccountIdOrderByName(request.getAccountId());
        var categoryMap = categories.stream()
                .collect(Collectors.toMap(Category::getId, Function.identity()));
        var category = Objects.nonNull(request.getCategoryId())
                ? categoryMap.get(request.getCategoryId())
                : null;
        if (Objects.nonNull(request.getCategoryId()) && Objects.isNull(category))
            throw new ProcessException("Категория не найдена");
        var uncategorized = Boolean.TRUE.equals(request.getUncategorized());

        var requestedTagIds = Optional.ofNullable(request.getTagIds())
                .orElseGet(Collections::emptyList)
                .stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        var accountTagIds = operationTagRepository.findAllByAccountId(request.getAccountId()).stream()
                .map(OperationTag::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        var selectedTagIds = requestedTagIds.stream()
                .filter(accountTagIds::contains)
                .collect(Collectors.toSet());
        var tagFilterActive = !requestedTagIds.isEmpty();

        var tickets = findTickets(request.getAccountId(), request.getPeriodBegin(),
                request.getPeriodEnd(), request.getTicketDirection());
        var ticketDates = tickets.stream()
                .filter(ticket -> Objects.nonNull(ticket.getId()) && Objects.nonNull(ticket.getDate()))
                .collect(Collectors.toMap(Ticket::getId, Ticket::getDate, (first, second) -> first));
        var ticketDirections = tickets.stream()
                .filter(ticket -> Objects.nonNull(ticket.getId())
                        && Objects.nonNull(ticket.getTicketDirection()))
                .collect(Collectors.toMap(Ticket::getId, Ticket::getTicketDirection, (first, second) -> first));

        var operations = findOperations(tickets).stream()
                .filter(operation -> isOperationBelongsToOperationsRequest(operation, category, uncategorized))
                .filter(operation -> isOperationContainsTags(operation, tagFilterActive, selectedTagIds))
                .toList();

        var totalSum = BigDecimal.ZERO;
        var incomeSum = BigDecimal.ZERO;
        var expenseSum = BigDecimal.ZERO;
        for (Operation operation : operations) {
            var sum = Optional.ofNullable(operation.getSum()).orElse(BigDecimal.ZERO);
            totalSum = totalSum.add(sum);
            if (Objects.equals(ticketDirections.get(operation.getTicketId()), TicketDirectionEnum.INCOME))
                incomeSum = incomeSum.add(sum);
            else if (Objects.equals(ticketDirections.get(operation.getTicketId()), TicketDirectionEnum.EXPENDITURE))
                expenseSum = expenseSum.add(sum);
        }

        var resultOperations = operations.stream()
                .sorted(Comparator
                        .comparing((Operation operation) -> ticketDates.get(operation.getTicketId()),
                                Comparator.nullsLast(LocalDate::compareTo))
                        .thenComparing(Operation::getId, Comparator.nullsLast(Long::compareTo)))
                .map(operation -> toReportOperation(operation, ticketDates, ticketDirections, categoryMap))
                .toList();

        var categoryName = uncategorized
                ? UNCATEGORIZED_NAME
                : Objects.nonNull(category) ? category.getName() : UNCATEGORIZED_NAME;

        log.info("расшифровка сформирована: операций [{}]", resultOperations.size());
        return ReportOperationsResponseDto.builder()
                .request(request)
                .categoryName(categoryName)
                .totalSum(totalSum)
                .incomeSum(incomeSum)
                .expenseSum(expenseSum)
                .operations(resultOperations)
                .build();
    }

    private void validateRequest(ReportRequestDto request) {
        if (Objects.isNull(request))
            throw new ProcessException("Запрос отчёта не заполнен");
        if (Objects.isNull(request.getAccountId()))
            throw new ProcessException("Не указан счёт");
        if (Objects.isNull(request.getDiscreteness()))
            throw new ProcessException("Не указана дискретность отчёта");
        if (Objects.isNull(request.getPeriodBegin()) || Objects.isNull(request.getPeriodEnd()))
            throw new ProcessException("Не указан период отчёта");
        if (request.getPeriodBegin().isAfter(request.getPeriodEnd()))
            throw new ProcessException("Начало периода не может быть позже окончания");
    }

    private void validateOperationsRequest(ReportOperationsRequestDto request) {
        if (Objects.isNull(request))
            throw new ProcessException("Запрос расшифровки не заполнен");
        if (Objects.isNull(request.getAccountId()))
            throw new ProcessException("Не указан счёт");
        if (Objects.isNull(request.getPeriodBegin()) || Objects.isNull(request.getPeriodEnd()))
            throw new ProcessException("Не указан период расшифровки");
        if (request.getPeriodBegin().isAfter(request.getPeriodEnd()))
            throw new ProcessException("Начало периода не может быть позже окончания");
        if (Objects.isNull(request.getCategoryId()) && !Boolean.TRUE.equals(request.getUncategorized()))
            throw new ProcessException("Не указана категория расшифровки");
        if (Objects.nonNull(request.getCategoryId()) && Boolean.TRUE.equals(request.getUncategorized()))
            throw new ProcessException("Категория и признак 'без категории' не могут быть заданы одновременно");
    }

    private List<Ticket> findTickets(ReportRequestDto request) {
        return findTickets(request.getAccountId(), request.getPeriodBegin(),
                request.getPeriodEnd(), request.getTicketDirection());
    }

    private List<Ticket> findTickets(Long accountId,
                                     LocalDate periodBegin,
                                     LocalDate periodEnd,
                                     TicketDirectionEnum ticketDirection) {
        if (Objects.isNull(ticketDirection)) {
            return ticketRepository.findByAccountIdAndDateBetweenOrderByDateAsc(
                    accountId, periodBegin, periodEnd);
        }
        return ticketRepository.findByAccountIdAndDateBetweenAndTicketDirectionOrderByDateAsc(
                accountId, periodBegin, periodEnd, ticketDirection);
    }

    private List<Operation> findOperations(List<Ticket> tickets) {
        if (tickets.isEmpty())
            return List.of();
        var ticketIds = tickets.stream()
                .map(Ticket::getId)
                .filter(Objects::nonNull)
                .toList();
        if (ticketIds.isEmpty())
            return List.of();
        return operationRepository.findByTicketIdInAndIsActiveTrue(ticketIds);
    }

    private Set<Long> resolveIncludedCategoryIds(Set<Long> requestedCategoryIds,
                                                 List<Category> categories,
                                                 Map<Long, Category> categoryMap) {
        if (requestedCategoryIds.isEmpty())
            return categories.stream()
                    .map(Category::getId)
                    .collect(Collectors.toSet());

        var result = new HashSet<Long>();
        for (Long categoryId : requestedCategoryIds) {
            var category = categoryMap.get(categoryId);
            if (Objects.isNull(category))
                continue;
            result.add(category.getId());
            // Выбор верхней категории включает все её подкатегории.
            if (Objects.isNull(category.getParent())) {
                categories.stream()
                        .filter(child -> Objects.equals(child.getParent(), category.getId()))
                        .map(Category::getId)
                        .forEach(result::add);
            }
        }
        return result;
    }

    private List<RowDefinition> buildRowDefinitions(List<Category> categories,
                                                    Map<Long, Category> categoryMap,
                                                    Set<Long> includedCategoryIds) {
        var roots = new LinkedHashMap<Long, Category>();
        for (Category category : categories) {
            if (!includedCategoryIds.contains(category.getId()))
                continue;
            var root = findRoot(category, categoryMap);
            roots.putIfAbsent(root.getId(), root);
        }

        var result = new ArrayList<RowDefinition>();
        for (Category root : roots.values()) {
            var rowCategories = categories.stream()
                    .filter(category -> includedCategoryIds.contains(category.getId()))
                    .filter(category -> Objects.equals(findRoot(category, categoryMap).getId(), root.getId()))
                    .toList();
            var subCategories = rowCategories.stream()
                    .filter(category -> !Objects.equals(category.getId(), root.getId()))
                    .toList();
            result.add(new RowDefinition(root.getId(), root, subCategories,
                    includedCategoryIds.contains(root.getId())));
        }
        return result;
    }

    private RowDefinition createUncategorizedRowDefinition() {
        return new RowDefinition(null, null, List.of(), true);
    }

    private Category findRoot(Category category, Map<Long, Category> categoryMap) {
        var current = category;
        var visited = new HashSet<Long>();
        while (Objects.nonNull(current.getParent()) && visited.add(current.getId())) {
            var parent = categoryMap.get(current.getParent());
            if (Objects.isNull(parent))
                break;
            current = parent;
        }
        return current;
    }

    private boolean isOperationBelongsToReport(Operation operation,
                                               boolean categoryFilterActive,
                                               Set<Long> includedCategoryIds) {
        if (!categoryFilterActive)
            return true;
        return Objects.nonNull(operation.getCategoryId())
                && includedCategoryIds.contains(operation.getCategoryId());
    }

    private boolean isOperationBelongsToOperationsRequest(Operation operation,
                                                          Category category,
                                                          boolean uncategorized) {
        if (uncategorized)
            return Objects.isNull(operation.getCategoryId());
        return Objects.equals(operation.getCategoryId(), category.getId());
    }

    private boolean isOperationContainsTags(Operation operation,
                                            boolean tagFilterActive,
                                            Set<Long> selectedTagIds) {
        if (!tagFilterActive)
            return true;
        if (Objects.isNull(operation.getTags()))
            return false;
        return operation.getTags().stream()
                .map(OperationTag::getId)
                .filter(Objects::nonNull)
                .anyMatch(selectedTagIds::contains);
    }

    private ReportOperationDto toReportOperation(Operation operation,
                                                 Map<Long, LocalDate> ticketDates,
                                                 Map<Long, TicketDirectionEnum> ticketDirections,
                                                 Map<Long, Category> categoryMap) {
        var category = Objects.isNull(operation.getCategoryId())
                ? null
                : categoryMap.get(operation.getCategoryId());
        var tags = Objects.isNull(operation.getTags())
                ? List.<OperationTagDto>of()
                : operation.getTags().stream()
                .sorted(Comparator.comparing(OperationTag::getName,
                        Comparator.nullsLast(String::compareToIgnoreCase)))
                .map(operationTagMapper::toDto)
                .toList();
        return ReportOperationDto.builder()
                .id(operation.getId())
                .date(ticketDates.get(operation.getTicketId()))
                .name(operation.getName())
                .comment(operation.getComment())
                .categoryId(operation.getCategoryId())
                .categoryName(Objects.isNull(category) ? UNCATEGORIZED_NAME : category.getName())
                .sum(Optional.ofNullable(operation.getSum()).orElse(BigDecimal.ZERO))
                .ticketDirection(ticketDirections.get(operation.getTicketId()))
                .tags(tags)
                .build();
    }

    private List<ReportPeriod> buildPeriods(LocalDate periodBegin,
                                            LocalDate periodEnd,
                                            ReportDiscreteness discreteness) {
        var result = new ArrayList<ReportPeriod>();
        var cursor = periodBegin;
        long order = 1;
        while (!cursor.isAfter(periodEnd)) {
            LocalDate bucketStart;
            LocalDate bucketEnd;
            switch (discreteness) {
                case DAY -> {
                    bucketStart = cursor;
                    bucketEnd = cursor;
                }
                case WEEK -> {
                    var weekStart = cursor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                    var weekEnd = weekStart.plusDays(6);
                    bucketStart = weekStart.isBefore(periodBegin) ? periodBegin : weekStart;
                    bucketEnd = weekEnd.isAfter(periodEnd) ? periodEnd : weekEnd;
                }
                case MONTH -> {
                    var monthStart = cursor.withDayOfMonth(1);
                    var monthEnd = cursor.with(TemporalAdjusters.lastDayOfMonth());
                    bucketStart = monthStart.isBefore(periodBegin) ? periodBegin : monthStart;
                    bucketEnd = monthEnd.isAfter(periodEnd) ? periodEnd : monthEnd;
                }
                case YEAR -> {
                    var yearStart = cursor.withDayOfYear(1);
                    var yearEnd = cursor.with(TemporalAdjusters.lastDayOfYear());
                    bucketStart = yearStart.isBefore(periodBegin) ? periodBegin : yearStart;
                    bucketEnd = yearEnd.isAfter(periodEnd) ? periodEnd : yearEnd;
                }
                default -> throw new ProcessException("Неизвестная дискретность отчёта");
            }
            result.add(new ReportPeriod(order++, bucketStart, bucketEnd));
            cursor = bucketEnd.plusDays(1);
        }
        return result;
    }

    private Map<Long, Map<Long, CellAggregate>> aggregateOperations(
            List<Operation> operations,
            Map<Long, LocalDate> ticketDates,
            Map<Long, TicketDirectionEnum> ticketDirections,
            List<ReportPeriod> periods,
            Map<Long, Category> categoryMap) {
        var result = new HashMap<Long, Map<Long, CellAggregate>>();
        if (operations.isEmpty())
            return result;

        NavigableMap<LocalDate, ReportPeriod> periodsByStart = new TreeMap<>();
        periods.forEach(period -> periodsByStart.put(period.start(), period));

        for (Operation operation : operations) {
            var operationDate = ticketDates.get(operation.getTicketId());
            if (Objects.isNull(operationDate))
                continue;
            var periodEntry = periodsByStart.floorEntry(operationDate);
            if (Objects.isNull(periodEntry))
                continue;
            var period = periodEntry.getValue();

            var category = Objects.isNull(operation.getCategoryId())
                    ? null
                    : categoryMap.get(operation.getCategoryId());
            var root = Objects.isNull(category) ? null : findRoot(category, categoryMap);
            var rowKey = Objects.isNull(root) ? null : root.getId();
            var sumKey = Objects.isNull(category) ? null : category.getId();
            var sumName = Objects.isNull(category) ? UNCATEGORIZED_NAME : category.getName();

            var cell = result
                    .computeIfAbsent(rowKey, key -> new HashMap<>())
                    .computeIfAbsent(period.order(), key -> new CellAggregate());
            var sum = Optional.ofNullable(operation.getSum()).orElse(BigDecimal.ZERO);
            cell.total = cell.total.add(sum);

            var categoryAggregate = cell.sums.computeIfAbsent(sumKey,
                    key -> new SumAggregate(sumKey, sumName));
            categoryAggregate.sum = categoryAggregate.sum.add(sum);

            var direction = ticketDirections.get(operation.getTicketId());
            if (Objects.equals(direction, TicketDirectionEnum.INCOME)) {
                cell.income = cell.income.add(sum);
                categoryAggregate.income = categoryAggregate.income.add(sum);
            } else if (Objects.equals(direction, TicketDirectionEnum.EXPENDITURE)) {
                cell.expense = cell.expense.add(sum);
                categoryAggregate.expense = categoryAggregate.expense.add(sum);
            }

            if (Objects.nonNull(operation.getTags())) {
                for (OperationTag tag : operation.getTags()) {
                    var tagKey = Objects.nonNull(tag.getId())
                            ? "id:" + tag.getId()
                            : "name:" + tag.getName();
                    var tagAggregate = categoryAggregate.tags.computeIfAbsent(tagKey,
                            key -> new TagAggregate(tag.getId(), tag.getName()));
                    tagAggregate.sum = tagAggregate.sum.add(sum);
                }
            }
        }
        return result;
    }

    private List<ReportRowDto> buildRows(List<RowDefinition> rowDefinitions,
                                         Map<Long, Map<Long, CellAggregate>> aggregations,
                                         List<ReportPeriod> periods) {
        var rows = new ArrayList<ReportRowDto>();
        for (RowDefinition rowDefinition : rowDefinitions) {
            var rowAggregation = aggregations.getOrDefault(rowDefinition.rowKey(), Collections.emptyMap());
            var cells = new ArrayList<ReportCellDto>();
            var rowTotal = BigDecimal.ZERO;
            var rowIncome = BigDecimal.ZERO;
            var rowExpense = BigDecimal.ZERO;
            for (ReportPeriod period : periods) {
                var cell = rowAggregation.get(period.order());
                var cellTotal = Objects.isNull(cell) ? BigDecimal.ZERO : cell.total;
                var cellIncome = Objects.isNull(cell) ? BigDecimal.ZERO : cell.income;
                var cellExpense = Objects.isNull(cell) ? BigDecimal.ZERO : cell.expense;
                cells.add(ReportCellDto.builder()
                        .cellOrder(period.order())
                        .totalSum(cellTotal)
                        .incomeSum(cellIncome)
                        .expenseSum(cellExpense)
                        .sums(buildCellSums(rowDefinition, cell))
                        .build());
                rowTotal = rowTotal.add(cellTotal);
                rowIncome = rowIncome.add(cellIncome);
                rowExpense = rowExpense.add(cellExpense);
            }
            rows.add(ReportRowDto.builder()
                    .rowTitle(buildRowTitle(rowDefinition))
                    .rowTotal(rowTotal)
                    .rowIncome(rowIncome)
                    .rowExpense(rowExpense)
                    .cells(cells)
                    .build());
        }
        return rows;
    }

    private ReportRowTitleDto buildRowTitle(RowDefinition rowDefinition) {
        if (Objects.isNull(rowDefinition.root())) {
            return ReportRowTitleDto.builder()
                    .category(CategoryDto.builder().name(UNCATEGORIZED_NAME).build())
                    .subCategories(List.of())
                    .categoryOrder(List.of())
                    .rootIncluded(Boolean.TRUE)
                    .build();
        }

        var categoryOrder = new ArrayList<Long>();
        categoryOrder.add(rowDefinition.root().getId());
        rowDefinition.subCategories().forEach(subCategory -> categoryOrder.add(subCategory.getId()));

        return ReportRowTitleDto.builder()
                .category(categoryMapper.toDto(rowDefinition.root()))
                .subCategories(rowDefinition.subCategories().stream()
                        .map(categoryMapper::toDto)
                        .toList())
                .categoryOrder(categoryOrder)
                .rootIncluded(rowDefinition.rootIncluded())
                .build();
    }

    private List<ReportCellSumDto> buildCellSums(RowDefinition rowDefinition, CellAggregate cell) {
        if (Objects.isNull(cell) || cell.sums.isEmpty())
            return List.of();

        if (Objects.isNull(rowDefinition.root())) {
            var uncategorized = cell.sums.get(null);
            return Objects.isNull(uncategorized)
                    ? List.of()
                    : List.of(toCellSum(uncategorized));
        }

        var result = new ArrayList<ReportCellSumDto>();
        if (rowDefinition.rootIncluded()) {
            var rootSum = cell.sums.get(rowDefinition.root().getId());
            if (Objects.nonNull(rootSum))
                result.add(toCellSum(rootSum));
        }
        for (Category subCategory : rowDefinition.subCategories()) {
            var subCategorySum = cell.sums.get(subCategory.getId());
            if (Objects.nonNull(subCategorySum))
                result.add(toCellSum(subCategorySum));
        }
        return result;
    }

    private ReportCellSumDto toCellSum(SumAggregate categoryAggregate) {
        var tags = categoryAggregate.tags.values().stream()
                .sorted(Comparator.comparing((TagAggregate tag) -> tag.name,
                        Comparator.nullsLast(String::compareToIgnoreCase)))
                .map(tag -> ReportCellSumDto.builder()
                        .id(tag.id)
                        .name(tag.name)
                        .sum(tag.sum)
                        .tags(List.of())
                        .build())
                .toList();
        return ReportCellSumDto.builder()
                .id(categoryAggregate.id)
                .name(categoryAggregate.name)
                .sum(categoryAggregate.sum)
                .incomeSum(categoryAggregate.income)
                .expenseSum(categoryAggregate.expense)
                .tags(tags)
                .build();
    }

    private List<ReportCellTotalDto> buildCellTotals(List<ReportRowDto> rows, List<ReportPeriod> periods) {
        var result = new ArrayList<ReportCellTotalDto>();
        for (ReportPeriod period : periods) {
            var total = BigDecimal.ZERO;
            var income = BigDecimal.ZERO;
            var expense = BigDecimal.ZERO;
            for (ReportRowDto row : rows) {
                for (ReportCellDto cell : row.getCells()) {
                    if (Objects.equals(cell.getCellOrder(), period.order())) {
                        total = total.add(Optional.ofNullable(cell.getTotalSum()).orElse(BigDecimal.ZERO));
                        income = income.add(Optional.ofNullable(cell.getIncomeSum()).orElse(BigDecimal.ZERO));
                        expense = expense.add(Optional.ofNullable(cell.getExpenseSum()).orElse(BigDecimal.ZERO));
                        break;
                    }
                }
            }
            result.add(ReportCellTotalDto.builder()
                    .order(period.order())
                    .start(period.start())
                    .end(period.end())
                    .totalAmount(total)
                    .incomeAmount(income)
                    .expenseAmount(expense)
                    .build());
        }
        return result;
    }

    private record ReportPeriod(Long order, LocalDate start, LocalDate end) {
    }

    private record RowDefinition(Long rowKey, Category root, List<Category> subCategories, boolean rootIncluded) {
    }

    private static class CellAggregate {
        private BigDecimal total = BigDecimal.ZERO;
        private BigDecimal income = BigDecimal.ZERO;
        private BigDecimal expense = BigDecimal.ZERO;
        private final Map<Long, SumAggregate> sums = new LinkedHashMap<>();
    }

    private static class SumAggregate {
        private final Long id;
        private final String name;
        private BigDecimal sum = BigDecimal.ZERO;
        private BigDecimal income = BigDecimal.ZERO;
        private BigDecimal expense = BigDecimal.ZERO;
        private final Map<String, TagAggregate> tags = new LinkedHashMap<>();

        private SumAggregate(Long id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    private static class TagAggregate {
        private final Long id;
        private final String name;
        private BigDecimal sum = BigDecimal.ZERO;

        private TagAggregate(Long id, String name) {
            this.id = id;
            this.name = name;
        }
    }
}
