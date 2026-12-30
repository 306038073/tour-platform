package com.tourism.content.feign;

import com.tourism.common.result.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

/** 调用 tour-user 发站内信（内部接口带 X-Internal-Token）。 */
@FeignClient(name = "tour-user", contextId = "userNotifyClient",
        configuration = com.tourism.content.config.FeignConfig.class)
public interface UserNotifyClient {

    @PostMapping("/internal/notify")
    R<Void> notify(@RequestBody Map<String, Object> body);
}
