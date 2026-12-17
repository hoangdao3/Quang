package com.clinic.forecast;

import java.time.LocalDate;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import lombok.RequiredArgsConstructor;

/** Seven-day demand estimate from actual consumption, using a daily historical mean. */
@RestController
@RequestMapping("/api/forecast")
@RequiredArgsConstructor
public class ForecastController {
    private final JdbcTemplate jdbc;
    private final com.clinic.config.StaffBranch staffBranch;
    public record BatchRequest(UUID branch_id, List<UUID> product_ids, Integer history_days) {}

    @GetMapping("/branch/{branchId}/products")
    public List<Map<String,Object>> branchProducts(@PathVariable UUID branchId) {
        branchId = staffBranch.resolve(branchId);
        return jdbc.queryForList("SELECT p.id AS product_id, p.product_name, i.quantity FROM inventory i JOIN products p ON p.id=i.product_id WHERE i.branch_id=? ORDER BY p.product_name", branchId);
    }

    @PostMapping({"/medicine/batch", "/supply/batch"})
    public Map<String,Object> batch(@RequestBody BatchRequest request) {
        if (request.product_ids() == null || request.product_ids().isEmpty() || request.product_ids().size() > 100)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chọn từ 1 đến 100 sản phẩm.");
        Map<String,Object> result = new LinkedHashMap<>();
        UUID branchId = staffBranch.resolve(request.branch_id());
        for (UUID id : request.product_ids()) result.put(id.toString(), estimate(branchId, id, request.history_days()));
        return result;
    }

    @GetMapping({"/medicine/{branchId}/{productId}", "/supply/{branchId}/{productId}"})
    public Object single(@PathVariable UUID branchId, @PathVariable UUID productId,
                         @RequestParam(defaultValue="730", name="history_days") Integer historyDays) {
        var result = estimate(staffBranch.resolve(branchId), productId, historyDays);
        if (!Boolean.TRUE.equals(result.get("success")))
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, result.get("error").toString());
        return result.get("forecast");
    }

    private Map<String,Object> estimate(UUID branchId, UUID productId, Integer requestedDays) {
        int days = requestedDays == null ? 730 : Math.max(1, Math.min(3650, requestedDays));
        var names = jdbc.queryForList("SELECT product_name FROM products WHERE id=?", String.class, productId);
        if (names.isEmpty()) return Map.of("success", false, "product_name", "", "error", "Không tìm thấy sản phẩm.");
        String branchClause = branchId == null ? "" : " AND b.branch_id=?";
        String query = "SELECT COALESCE(SUM(l.quantity),0) AS used, COUNT(DISTINCT b.paid_at::date) AS data_points FROM bill_lines l JOIN bills b ON b.id=l.bill_id WHERE l.product_id=? AND b.status='PAID' AND b.paid_at >= CURRENT_DATE - ?::integer" + branchClause;
        var totals = branchId == null ? jdbc.queryForMap(query, productId, days) : jdbc.queryForMap(query, productId, days, branchId);
        int points = ((Number) totals.get("data_points")).intValue();
        if (points == 0) return Map.of("success", false, "product_name", names.getFirst(), "data_points", 0, "error", "Chưa có lịch sử tiêu thụ đã thanh toán để dự báo.");
        double average = ((Number) totals.get("used")).doubleValue() / days;
        List<Map<String,Object>> forecast = new ArrayList<>();
        for (int day = 1; day <= 7; day++) forecast.add(Map.of("ds", LocalDate.now().plusDays(day).toString(), "yhat", average, "yhat_lower", 0, "yhat_upper", average, "trend", average));
        return Map.of("success", true, "product_name", names.getFirst(), "data_points", points, "forecast", forecast);
    }
}
