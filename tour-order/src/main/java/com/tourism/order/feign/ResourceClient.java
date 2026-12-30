package com.tourism.order.feign;

import com.tourism.common.result.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.Map;

/**
 * 调用 tour-resource（票种详情 + 分时库存预扣/释放）。
 * 路径带 /internal 前缀（resource 服务的内部接口，网关不转发 /internal）：
 * 注意：当前 resource 的预扣/释放接口在 /api/v1/resource/admin/stock/... 下，M3 先用它们（带内部密钥头）。
 */
@FeignClient(name = "tour-resource", contextId = "resourceClient",
        configuration = com.tourism.order.config.FeignConfig.class)
public interface ResourceClient {

    @GetMapping("/api/v1/resource/ticket/{id}")
    R<Map<String, Object>> ticketDetail(@PathVariable("id") Long id);

    @PostMapping("/api/v1/resource/admin/stock/pre-deduct")
    R<Map<String, Object>> preDeduct(@RequestBody Map<String, Object> body);

    @PostMapping("/api/v1/resource/admin/stock/release")
    R<Map<String, Object>> release(@RequestBody Map<String, Object> body);

    @GetMapping("/api/v1/resource/stock")
    R<List<Map<String, Object>>> stockCalendar(@org.springframework.web.bind.annotation.RequestParam("ticketTypeId") Long ticketTypeId,
                                                @org.springframework.web.bind.annotation.RequestParam("from") String from,
                                                @org.springframework.web.bind.annotation.RequestParam("days") int days);
}
