package com.tourism.gateway.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 项目门户页：浏览器直接打开 http://localhost:8080/ 就能看到“能点什么”的导航，不再是 404 或一大段 JSON。
 * 纯后端服务，页面不依赖任何外网资源，离线/答辩现场都能用。
 */
@RestController
public class PortalController {

    @Value("${spring.cloud.discovery.nacos.server-addr:127.0.0.1:18848}")
    private String nacosAddr;

    @GetMapping(value = {"/", "/index.html"}, produces = MediaType.TEXT_HTML_VALUE)
    public String index() {
        String nacos = nacosAddr == null ? "127.0.0.1:18848" : nacosAddr;
        String base = nacos.contains("://") ? nacos : "http://" + nacos;
        return "<!doctype html><html lang=\"zh-CN\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                + "<title>智慧文旅平台 · 开发门户</title><style>"
                + "*{box-sizing:border-box}body{margin:0;font-family:-apple-system,'Segoe UI','Microsoft YaHei',sans-serif;background:#0f172a;color:#e2e8f0}"
                + ".wrap{max-width:960px;margin:0 auto;padding:40px 20px}h1{font-size:28px;margin:0 0 6px}p.sub{color:#94a3b8;margin:0 0 28px}"
                + "h2{font-size:16px;color:#7dd3fc;margin:26px 0 10px}.grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(260px,1fr));gap:12px}"
                + "a.card{display:block;background:#1e293b;border:1px solid #334155;border-radius:12px;padding:14px 16px;text-decoration:none;color:#e2e8f0;transition:.15s}"
                + "a.card:hover{border-color:#38bdf8;transform:translateY(-1px)}.card b{display:block;margin-bottom:4px}"
                + ".card span{font-size:12px;color:#94a3b8;word-break:break-all}code{background:#0b1220;padding:1px 6px;border-radius:4px;color:#a5f3fc}"
                + ".demo{background:#1e293b;border:1px dashed #38bdf8;border-radius:12px;padding:12px 16px;font-size:13px;line-height:1.9}"
                + ".tag{display:inline-block;background:#0ea5e9;color:#fff;border-radius:6px;padding:1px 8px;font-size:12px;margin-right:6px}"
                + "</style></head><body><div class=\"wrap\">"
                + "<h1>智慧文旅平台 · 开发门户</h1><p class=\"sub\">网关统一入口 <code>" + "http://localhost:8080" + "</code> · Nacos 控制台 <code>" + base + "/nacos</code>（账号 nacos / 密码 nacos）</p>"
                + "<h2>先看点东西（只读，直接点开）</h2><div class=\"grid\">"
                + "<a class=\"card\" href=\"/explore.html\" target=\"_blank\"><b>✦ 探索页（简约地图 · 点景点出卡片）</b><span>GET /explore.html</span></a>"
                                + "<a class=\"card\" href=\"/trip.html\" target=\"_blank\"><b>✦ 帮我排行程（AI 行程规划：真实路线/天气/票价）</b><span>GET /trip.html</span></a>"
+ "<a class=\"card\" href=\"/admin.html\" target=\"_blank\"><b>⚙ 管理后台（总览/订单/核销/审核/营销/资源/敏感词）</b><span>GET /admin.html（admin / Admin@123）</span></a>"
                + "<a class=\"card\" href=\"/api/v1/resource/scenic\"><b>景区列表</b><span>GET /api/v1/resource/scenic</span></a>"
                + "<a class=\"card\" href=\"/api/v1/resource/scenic/1\"><b>景区详情（滕王阁）</b><span>GET /api/v1/resource/scenic/1</span></a>"
                + "<a class=\"card\" href=\"/api/v1/resource/spot?scenicId=1\"><b>景点（景区 id=1 下）</b><span>GET /api/v1/resource/spot?scenicId=1</span></a>"
                + "<a class=\"card\" href=\"/api/v1/resource/event?upcoming=1\"><b>即将到来的活动（演出/烟花秀…）</b><span>GET /api/v1/resource/event?upcoming=1</span></a>"
                + "<a class=\"card\" href=\"/api/v1/resource/ticket?scenicId=1\"><b>票种（景区 id=1）</b><span>GET /api/v1/resource/ticket?scenicId=1</span></a>"
                + "<a class=\"card\" href=\"/api/v1/resource/food/shop\"><b>美食店铺</b><span>GET /api/v1/resource/food/shop</span></a>"
                + "<a class=\"card\" href=\"/api/v1/lodging/homestay\"><b>住宿</b><span>GET /api/v1/lodging/hotel</span></a>"
                + "<a class=\"card\" href=\"/api/v1/user/options\"><b>偏好标签字典（前端下拉用）</b><span>GET /api/v1/user/options</span></a>"
                + "<a class=\"card\" href=\"/api/v1/order/coupon/available\"><b>可领优惠券（M3）</b><span>GET /api/v1/order/coupon/available</span></a>"
                + "<a class=\"card\" href=\"/api/v1/user/ping\"><b>健康探针</b><span>GET /api/v1/user/ping</span></a>"
                + "</div>"
                + "<h2>现在还没做（M3 起）</h2><div class=\"demo\"><span class=\"tag\">下一步</span>登录/下单/支付/我的订单等写操作接口需要 JWT，等 M3 交易订单做完再给你页面入口。"
                + "现在可以用 <code>curl</code> 调管理端接口（管理员 admin / Admin@123 先调 /api/v1/user/admin/login 拿 token）。</div>"
                + "<h2>开发工具</h2><div class=\"grid\">"
                + "<a class=\"card\" href=\"" + base + "/nacos/#/serviceManagement?namespace=dev\" target=\"_blank\"><b>Nacos 控制台（已定位 dev 命名空间）</b><span>" + base + "/nacos → 服务管理 → 服务列表 → 命名空间 dev（共 8 个服务）</span></a>"
                + "<a class=\"card\" href=\"http://localhost:8080/actuator/gateway/routes\"><b>网关路由表</b><span>GET /actuator/gateway/routes（确认 7 条 lb:// 路由都在）</span></a>"
                + "</div></div></body></html>";
    }
}
