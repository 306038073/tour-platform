package com.tourism.order.feign;

import com.tourism.common.result.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

/**
 * 调用 tour-lodging（房型详情 + 房态预扣/释放）。
 */
@FeignClient(name = "tour-lodging", contextId = "lodgingClient",
        configuration = com.tourism.order.config.FeignConfig.class)
public interface LodgingClient {

    @GetMapping("/api/v1/lodging/room/{id}")
    R<Map<String, Object>> roomDetail(@PathVariable("id") Long id);

    @PostMapping("/api/v1/lodging/admin/room/pre-deduct")
    R<Map<String, Object>> preDeduct(@RequestBody Map<String, Object> body);

    @PostMapping("/api/v1/lodging/admin/room/release")
    R<Map<String, Object>> release(@RequestBody Map<String, Object> body);
}
