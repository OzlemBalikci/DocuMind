package com.documind.platform.api;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PageMeta(
        @JsonProperty("page") int page,
        int size,
        @JsonProperty("total") long totalElements,
        int totalPages,
        boolean hasNext,
        boolean hasPrevious){

    public PageMeta {
        if (page < 1) throw new IllegalArgumentException("page must be >= 1");
        if (size < 1) throw new IllegalArgumentException("size must be >= 1");
        if (totalElements < 0) throw new IllegalArgumentException("totalElements must be >= 0");
    }

    public static PageMeta of(int zeroBasedPage, int size, long totalElements) {
        if(size < 1) throw new IllegalArgumentException("size must be >=1");

        int page = zeroBasedPage + 1;
        int totalPages = (int) ((totalElements + size - 1) / size);

        return new PageMeta(
                page,
                size,
                totalElements,
                totalPages,
                page < totalPages,
                page > 1
        );
    }
}
