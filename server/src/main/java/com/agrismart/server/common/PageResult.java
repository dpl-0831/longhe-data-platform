package com.agrismart.server.common;

import java.util.ArrayList;
import java.util.List;

/**
 * 分页返回结构，字段与接口设计报告保持一致。
 */
public record PageResult<T>(List<T> list, long total, int page, int size, int pages) {

    public static <T> PageResult<T> of(List<T> all, int page, int size) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(100, Math.max(1, size));
        int total = all.size();
        long offset = (long) (safePage - 1) * safeSize;
        int from = (int) Math.min(offset, total);
        int to = (int) Math.min(offset + safeSize, total);
        List<T> data = new ArrayList<>(all.subList(from, to));
        int pages = (int) Math.ceil((double) total / safeSize);
        return new PageResult<>(data, total, safePage, safeSize, pages);
    }
}
