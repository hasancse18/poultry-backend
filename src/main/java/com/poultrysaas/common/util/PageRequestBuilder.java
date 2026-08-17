package com.poultrysaas.common.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class PageRequestBuilder {

    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;

    private PageRequestBuilder() {
    }

    /**
     * Builds a {@link Pageable} from raw request params. {@code sort} is a
     * comma-separated list of {@code field[ asc|desc]} tokens, e.g.
     * {@code name,desc} or {@code createdAt,desc,name,asc}. The direction may
     * either be attached to a field ({@code name,desc}) or supplied as a
     * separate token. When {@code sort} is blank the {@code defaultSort} spec
     * is used instead.
     */
    public static Pageable build(int page, int size, String sort, String defaultSort) {
        int safePage = Math.max(page, 0);
        int safeSize = size > 0 && size <= MAX_SIZE ? size : DEFAULT_SIZE;

        String spec = (sort == null || sort.isBlank()) ? defaultSort : sort;
        List<Sort.Order> orders = parseOrders(spec);
        if (orders.isEmpty()) {
            return PageRequest.of(safePage, safeSize);
        }
        return PageRequest.of(safePage, safeSize, Sort.by(orders));
    }

    private static List<Sort.Order> parseOrders(String spec) {
        List<Sort.Order> orders = new ArrayList<>();
        if (spec == null) {
            return orders;
        }
        String[] tokens = spec.split(",");
        for (String rawToken : tokens) {
            String token = rawToken.trim();
            if (token.isBlank()) {
                continue;
            }
            String[] parts = token.split("\\s+");
            String field = parts[0];
            if (parts.length > 1) {
                orders.add(direction(field, parts[1]));
            } else if (isDirection(field) && !orders.isEmpty()) {
                Sort.Order last = orders.remove(orders.size() - 1);
                orders.add(direction(last.getProperty(), field));
            } else {
                orders.add(Sort.Order.asc(field));
            }
        }
        return orders;
    }

    private static Sort.Order direction(String field, String rawDirection) {
        return "desc".equalsIgnoreCase(rawDirection.trim())
                ? Sort.Order.desc(field)
                : Sort.Order.asc(field);
    }

    private static boolean isDirection(String token) {
        return "asc".equalsIgnoreCase(token) || "desc".equalsIgnoreCase(token);
    }
}
