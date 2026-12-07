package com.agrismart.server.common;

import org.springframework.http.HttpStatus;

import java.util.Comparator;
import java.util.Map;
import java.util.function.Function;

/**
 * 列表排序解析：sort=字段,asc|desc，字段必须命中各接口的白名单。
 */
public final class Sorts {

    private Sorts() {
    }

    public static <T> Comparator<T> apply(String sort,
                                          Map<String, Function<T, Comparable>> whitelist,
                                          Comparator<T> fallback) {
        if (sort == null || sort.isBlank()) {
            return fallback;
        }
        String[] parts = sort.split(",");
        String field = parts[0].trim();
        Function<T, Comparable> extractor = whitelist.get(field);
        if (extractor == null) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201,
                    "排序字段不在白名单内：" + field);
        }
        Comparator<T> comparator = Comparator.comparing(
                extractor, Comparator.<Comparable>naturalOrder());
        boolean desc = parts.length > 1 && "desc".equalsIgnoreCase(parts[1].trim());
        return desc ? comparator.reversed() : comparator;
    }
}
