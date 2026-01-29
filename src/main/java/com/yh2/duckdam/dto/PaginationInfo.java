package com.yh2.duckdam.dto;

import lombok.Data;

@Data
public class PaginationInfo
{
    private int currentPage;
    private int pageSize;
    private long totalCount;
    private int totalPages;
    private boolean hasNext;
    private boolean hasPrevious;
    private String nextPageLink;
    private String prevPageLink;
}
