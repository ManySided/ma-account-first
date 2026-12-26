package ru.make.account.core.arving.util;

import org.springframework.util.StringUtils;

public class SearchUtils {
    // Символы LIKE-шаблона из пользовательского ввода экранируются: '%' и '_' не должны
    // превращать подстроку в поиск по всему списку. Пробелы остаются разделителями слов.
    public static String likeText(String text) {
        if (StringUtils.hasLength(text)) {
            text = text.replace("\\", "\\\\")
                    .replace("%", "\\%")
                    .replace("_", "\\_")
                    .replace(" ", "%");
            text = text.toUpperCase();
            return "%" + text + "%";
        }
        return null;
    }
}
