package com.tourism.ai.feign;

import com.tourism.common.result.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/** 调 tour-resource：景区/景点/活动/票种/库存预扣释放（走服务名 lb://tour-resource）。 */
@FeignClient(name = "tour-resource", contextId = "aiResourceClient", configuration = AiFeignConfig.class)
public interface ResourceAiClient {

    @GetMapping("/api/v1/resource/scenic")
    R<List<Map<String, Object>>> scenicList(@RequestParam("city") String city);

    @GetMapping("/api/v1/resource/spot")
    R<List<Map<String, Object>>> spotList(@RequestParam("scenicId") Long scenicId);

    @GetMapping("/api/v1/resource/event")
    R<List<Map<String, Object>>> eventList(@RequestParam("from") String from, @RequestParam("to") String to);

    @GetMapping("/api/v1/resource/ticket")
    R<List<Map<String, Object>>> ticketList(@RequestParam("scenicId") Long scenicId);

    @GetMapping("/api/v1/resource/stock")
    R<List<Map<String, Object>>> stockList(@RequestParam("ticketTypeId") Long ticketTypeId,
                                            @RequestParam("from") String from, @RequestParam("days") int days);

    @GetMapping("/api/v1/resource/ticket/{id}")
    R<Map<String, Object>> ticketDetail(@PathVariable("id") Long id);
}
