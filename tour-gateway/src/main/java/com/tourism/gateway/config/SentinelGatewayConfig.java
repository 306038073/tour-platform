package com.tourism.gateway.config;

import com.alibaba.csp.sentinel.adapter.gateway.common.SentinelGatewayConstants;
import com.alibaba.csp.sentinel.adapter.gateway.common.api.ApiDefinition;
import com.alibaba.csp.sentinel.adapter.gateway.common.api.ApiPathPredicateItem;
import com.alibaba.csp.sentinel.adapter.gateway.common.api.ApiPredicateItem;
import com.alibaba.csp.sentinel.adapter.gateway.common.api.GatewayApiDefinitionManager;
import com.alibaba.csp.sentinel.adapter.gateway.common.rule.GatewayFlowRule;
import com.alibaba.csp.sentinel.adapter.gateway.common.rule.GatewayRuleManager;
import com.alibaba.csp.sentinel.adapter.gateway.sc.callback.BlockRequestHandler;
import com.alibaba.csp.sentinel.adapter.gateway.sc.callback.GatewayCallbackManager;
import com.alibaba.csp.sentinel.slots.block.RuleConstant;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

import java.util.HashSet;
import java.util.Set;

/**
 * Sentinel 网关流控（M1 基础配置，ADR-009：阈值可配置、规则集中在这里）。
 *
 * <ul>
 *   <li>登录/注册接口限流：防暴力破解、防刷（默认单 IP 每秒 10 次，可用 tour.sentinel.login-qps 调整）</li>
 *   <li>被限流时返回统一 JSON：HTTP 429 + {code:429, message:"请求太频繁，请稍后再试"}</li>
 * </ul>
 *
 * <p>不需要 Sentinel 控制台；以后接控制台时，这里的规则可改为从 Nacos 数据源动态下发。
 */
@Configuration
public class SentinelGatewayConfig {

    private static final Logger log = LoggerFactory.getLogger(SentinelGatewayConfig.class);

    public static final String API_LOGIN = "tour-login";
    public static final String API_USER_ADMIN_LOGIN = "tour-admin-login";

    @Value("${tour.sentinel.login-qps:10}")
    private double loginQps;

    @PostConstruct
    public void init() {
        initBlockHandler();
        initApiDefinitions();
        initGatewayRules();
        log.info("[sentinel] 网关流控已加载：登录/注册接口 {} QPS/秒", loginQps);
    }

    /** 被限流时的响应体：统一结构 + HTTP 429 */
    private void initBlockHandler() {
        BlockRequestHandler handler = (exchange, t) -> ServerResponse.status(HttpStatus.TOO_MANY_REQUESTS)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"code\":429,\"message\":\"请求太频繁，请稍后再试\",\"data\":null}");
        GatewayCallbackManager.setBlockHandler(handler);
    }

    /** 定义需要限流的路径分组（登录 + 注册 + 管理员登录） */
    private void initApiDefinitions() {
        Set<ApiDefinition> defs = new HashSet<>();

        Set<ApiPredicateItem> loginItems = new HashSet<>();
        loginItems.add(new ApiPathPredicateItem().setPattern("/api/v1/user/login")
                .setMatchStrategy(SentinelGatewayConstants.URL_MATCH_STRATEGY_EXACT));
        loginItems.add(new ApiPathPredicateItem().setPattern("/api/v1/user/register")
                .setMatchStrategy(SentinelGatewayConstants.URL_MATCH_STRATEGY_EXACT));
        defs.add(new ApiDefinition(API_LOGIN).setPredicateItems(loginItems));

        Set<ApiPredicateItem> adminLoginItems = new HashSet<>();
        adminLoginItems.add(new ApiPathPredicateItem().setPattern("/api/v1/user/admin/login")
                .setMatchStrategy(SentinelGatewayConstants.URL_MATCH_STRATEGY_EXACT));
        defs.add(new ApiDefinition(API_USER_ADMIN_LOGIN).setPredicateItems(adminLoginItems));

        GatewayApiDefinitionManager.loadApiDefinitions(defs);
    }

    /** 流控规则：按 IP 维度统计（parmItem 不填 = 按来源 IP），超过 QPS 拒绝 */
    private void initGatewayRules() {
        Set<GatewayFlowRule> rules = new HashSet<>();
        rules.add(new GatewayFlowRule(API_LOGIN)
                .setResourceMode(SentinelGatewayConstants.RESOURCE_MODE_CUSTOM_API_NAME)
                .setCount(loginQps)
                .setIntervalSec(1));
        rules.add(new GatewayFlowRule(API_USER_ADMIN_LOGIN)
                .setResourceMode(SentinelGatewayConstants.RESOURCE_MODE_CUSTOM_API_NAME)
                .setCount(Math.max(loginQps / 2, 1))
                .setIntervalSec(1));
        GatewayRuleManager.loadRules(rules);
    }
}
