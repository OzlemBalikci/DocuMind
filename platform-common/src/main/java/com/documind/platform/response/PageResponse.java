package com.documind.platform.response;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

public record PageResponse<T>(List<T> items, PageMeta pagination) {

    public PageResponse {
        Objects.requireNonNull(items, "items must not be null");
        Objects.requireNonNull(pagination, "pagination must not be null");
        items = List.copyOf(items);
    }

    public static <T> PageResponse<T> of(
            List<T> items,
            int zeroBasedPage,
            int size,
            long total
    ) {
        return new PageResponse<>(
                items,
                PageMeta.of(zeroBasedPage,size,total));
    }

    public <R> PageResponse<R> map(Function<? super T, ? extends R>mapper) {
        return new PageResponse<>(items.stream().<R>map(mapper).toList(), pagination);
    }
}
