package com.carenest.common.util;

/** Page bounds shared by the manager's inventory and staff lists. */
public final class Pagination {
    public static final int PAGE_SIZE = 20;
    private final int totalItems;
    private final int totalPages;
    private final int currentPage;

    public Pagination(int requestedPage, int totalItems) {
        this.totalItems = totalItems;
        totalPages = 1 + Math.max(0, totalItems - 1) / PAGE_SIZE;
        currentPage = Math.max(1, Math.min(requestedPage, totalPages));
    }

    public static int parsePage(String value) {
        if (value == null || value.isBlank()) return 1;
        try {
            return Math.max(1, Integer.parseInt(value.trim()));
        } catch (NumberFormatException ex) {
            return 1;
        }
    }

    public int getTotalItems() { return totalItems; }
    public int getTotalPages() { return totalPages; }
    public int getCurrentPage() { return currentPage; }
    public int getOffset() { return (currentPage - 1) * PAGE_SIZE; }
    public int getEndItem() { return currentPage == totalPages ? totalItems : currentPage * PAGE_SIZE; }
}
