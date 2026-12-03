package ru.make.account.core.arving.web.dto.report.rs;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.make.account.core.arving.web.dto.category.CategoryDto;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportRowTitleDto {
    CategoryDto category;
    List<CategoryDto> subCategories;
    /**
     * Порядок вывода категорий
     */
    List<Long> categoryOrder;
}
