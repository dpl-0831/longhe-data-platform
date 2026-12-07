package com.agrismart.server.common;

import org.springframework.http.HttpStatus;

import java.util.ArrayList;
import java.util.List;

/**
 * 分页返回结构，字段与接口设计报告保持一致。
 */
public record PageResult<T>(List<T> list, long total, int page, int size, int pages) {

    public static <T> PageResult<T> of(List<T> all, int page, int size) {
        if (page < 1) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201, "page 必须大于等于 1");
        }
        if (size < 1 || size > 100) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201, "size 必须在 1 到 100 之间");
        }
        int total = all.size();
        long offset = (long) (page - 1) * size;
        int from = (int) Math.min(offset, total);
        int to = (int) Math.min(offset + size, total);
        List<T> data = new ArrayList<>(all.subList(from, to));
        int pages = (int) Math.ceil((double) total / size);
        return new PageResult<>(data, total, page, size, pages);
    }
}
