package com.tourism.ai.feign;

import com.tourism.common.result.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/** 调 tour-content：评价/内容统计（运营助手的情绪分析、差评预警数据来源）。 */
@FeignClient(name = "tour-content", contextId = "aiContentClient", configuration = AiFeignConfig.class)
public interface ContentAiClient {

    @GetMapping("/api/v1/content/admin/stats")
    R<Map<String, Object>> stats();

    @GetMapping("/api/v1/content/admin/review/list")
    R<List<Map<String, Object>>> reviewList(@RequestParam(value = "page", defaultValue = "1") int page,
                                            @RequestParam(value = "size", defaultValue = "20") int size);
}
