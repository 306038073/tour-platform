# M6 接口契约 · AI 智能服务（tour-ai，网关前缀 /api/v1/ai/**）

> 2026-12-30 实现并实测。核心原则见 `外部数据接入设计.md`：**现实数值来自工具（高德/本地库），AI 只组织语言**。
> 所有接口经网关；「公开」= 免登录；「登录」= 任意用户；「ADMIN」= 管理员 token。

## 0. AI 网关三件套（答辩要点）

| 组件 | 在哪里 | 做什么 | 怎么验 |
|---|---|---|---|
| **语义缓存** | `gate/SemanticCache` | 不按原始问题原样缓存，而是把问题归一化为**意图键**（场景+版本+城市+天数+人数+预算+偏好排序+日期+交通+节奏），同义/换序的问题命中同一缓存；Redis 为主、MySQL `t_ai_semantic_cache` 回源；TTL 默认 1800s 可配；`PROMPT_VERSION=plan-v1` 升级版本即自然失效 | 连调两次同意图 plan：第二次 `cacheHit:true`、耗时 < 50ms |
| **级联路由** | `gate/CascadeRouter` | 先本地规则（不花钱/不依赖外网/稳定），配置 `AI_LLM_MODE=llm`+`AI_LLM_API_KEY` 后 AUTO 走大模型；大模型连续失败 3 次熔断 60s 自动回退本地规则；`routeMode=FAST/DEEP/AUTO` 可指定 | `GET /api/v1/ai/status` 看 `routerState`；`generatedBy.routeDecision` 显示本次决策 |
| **版本失效 + 指标** | `t_ai_invoke_log` + `GET /admin/metrics` | 每次调用记 scene/routeMode/model/cacheHit/fallback/latency；命中率、降级率、平均耗时实时出数；`POST /admin/cache/clear` 清缓存重跑做评测 | `admin/metrics` 返回 `cacheHitRate/avgLatencyMs/byScene/byModel` |

## 1. 行程规划（核心）

`POST /api/v1/ai/plan`（公开，游客可用；登录后会自动记会话）

```json
{ "city":"南昌", "days":2, "people":2, "budget":300, "preference":["历史","夜游"],
  "startDate":"2027-01-01", "transport":"WALKING", "travelStyle":"悠闲",
  "routeMode":"AUTO", "bypassCache":false }
```

返回 `data` 关键字段：
- `summary`：一句话总结（本地规则 / 大模型措辞）
- `dayPlans[]`：`{day,date,weather,events[],spots[]}`
  - `weather`：`{dayWeather,nightWeather,dayTemp,nightTemp,wind,source:"amap"}`（高德 3 天预报；超出范围/失败为 null 并写 warnings）
  - `events[]`：当天真实活动（烟花秀/灯光秀/展览，来自资源库）
  - `spots[]`：`{spotId,name,address,lng,lat,arriveTime,leaveTime,durationMin,highlights,history,costRef,openTime,rating, routeFromPrev?}`
  - `routeFromPrev`：`{from,to,mode,distanceMeters,durationMinutes,source:"amap"|"fallback"}`（高德步行/驾车真实路线）
- `budget`：`{people,budgetPerPerson,ticketPerPerson,ticketTotal,withinBudget,suggestion}`（按去过景区去重取最低价票）
- `tickets[]`：可选票种列表
- `generatedBy`：`{mode,routeDecision,routerState,llmConfigured,fallback,amapSegments,fallbackSegments,routeSource,weatherSource,cached,cacheHit}`
- `cacheHit`：是否命中语义缓存（命中时 `<200ms`）

**降级**：未配 `AMAP_KEY` 或高德超时 → 路线变 `fallback`（直线估算）、天气为 null、warnings 提醒，**不 500**。
**无景点**：返回 `error + warnings`（如城市没录景区）。

## 2. 行程保存 / 分享 / 同款路线

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| POST | `/plan/save` | 登录 | body `{title,city,days,summary,isPublic,plan:{…}}` → 返回 `planNo`（`PLAN-XXXX`） |
| GET | `/plan/my` | 登录 | 我的行程列表 |
| GET | `/plan/public?city=` | 公开 | 公开行程广场（按被抄次数排序） |
| GET | `/plan/{planNo}` | 公开（私有需本人） | 行程详情 |
| POST | `/plan/{planNo}/copy` | 公开 | 抄同款路线：`useCount+1` |
| DELETE | `/plan/{planNo}` | 本人 | 删除 |

## 3. 会话回放

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| GET | `/conversations` | 登录 | 最近 20 个会话（自动记录每次 plan） |
| GET | `/conversations/{id}/messages` | 本人 | 消息（user 提问 + assistant 结果 + model/cached） |

## 4. 语音导游（讲解词）

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| GET | `/guide/{spotId}` | 公开 | 返回 `{title,script,source}`：优先 `t_ai_knowledge`（category=SPOT，refId=spotId），无则 `source:none` 由前端用景点 history/highlights 兜底 |
| GET | `/knowledge?category=&keyword=` | 公开 | 知识库查询（SPOT/GUIDE/FAQ/COPY） |

前端播报走浏览器 Web Speech（`AI_TTS_MODE=browser`，不占配额）；以后换第三方 TTS 只换适配实现。

## 5. 知识库管理

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| GET | `/admin/knowledge?category=&keyword=` | ADMIN | 知识库列表（含禁用） |
| POST | `/admin/knowledge` | ADMIN | 新增/更新 `{id?,category,title,content,tags,refId}` |
| DELETE | `/admin/knowledge/{id}` | ADMIN | 删除 |

## 6. 反馈 + 运营助手 + 指标

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| POST | `/feedback` | 登录 | `{scene,refNo?,rating(1/-1),content}`，自动粗分情感 POSITIVE/NEGATIVE |
| GET | `/admin/feedback?sentiment=` | ADMIN | 反馈列表 |
| GET | `/admin/ops-report` | ADMIN | 运营简报：内容统计（Feign 调 tour-content）+ 反馈情感 + AI 指标 + 规则版建议（缓存命中偏低/差评≥3/熔断提醒） |
| GET | `/admin/metrics` | ADMIN | AI 指标（见上） |
| POST | `/admin/cache/clear?scene=` | ADMIN | 清空语义缓存（改模板/数据后清） |
| GET | `/status` | 公开 | 路由器状态/是否配了 LLM/熔断状态/版本/TTL |

## 7. 数据表（tour_ai，7 张，`sql/10-ai.sql`）

`t_ai_conversation` 会话 / `t_ai_message` 消息 / `t_ai_knowledge` 知识库 / `t_route_plan` 可分享行程 / `t_ai_feedback` 反馈 / `t_ai_invoke_log` 调用指标 / `t_ai_semantic_cache` 语义缓存落库

## 8. 页面

- **`/trip.html` 帮我排行程**（门户与探索页可进）：选偏好/日期/人数/预算/节奏/交通 → 生成行程（日期+天气 + 当日活动 + 每段真实路线 + 票价预算 + 高德/缓存标签）→「保存并公开」。
- 管理后台 `admin.html` 后续可加「AI 指标/反馈」面板（接口已就绪：`/api/v1/ai/admin/metrics`、`/ops-report`）。

## 9. 配置（`tour-ai/application.yml` 的 `ai.*`，可用环境变量覆盖）

| 配置 | 环境变量 | 默认 | 说明 |
|---|---|---|---|
| `ai.amap-key` | `AMAP_KEY` | 空 | 高德 Web 服务 Key（**用户级环境变量，勿进仓库**） |
| `ai.cache-ttl-seconds` | `AI_CACHE_TTL_SECONDS` | 1800 | 语义缓存 TTL |
| `ai.llm-mode` | `AI_LLM_MODE` | local | `local`/`llm` |
| `ai.llm-base-url` / `ai.llm-api-key` / `ai.llm-model` | `AI_LLM_BASE_URL` / `AI_LLM_API_KEY` / `AI_LLM_MODEL` | `https://api.deepseek.com` / 空 / `deepseek-chat` | OpenAI 兼容接口；没 key 时自动本地规则 |
| `ai.llm-timeout-ms` / `ai.llm-fail-threshold` / `ai.llm-cooldown-seconds` | — | 15000 / 3 / 60 | 熔断参数 |
| `ai.tts-mode` | `AI_TTS_MODE` | browser | 语音播报方式 |

> ⚠ **启动环境**：`start-all.ps1` 启动前会导入 User 级环境变量（AMAP_KEY、WX_* 等）。手工启动 Java 服务时请先确保当前终端有这些变量（新开 PowerShell 窗口不会自动加载 User 级变量，需重启会话或通过 System 环境变量）。

## 10. 实测记录（2026-12-30）

| 用例 | 结果 |
|---|---|
| 游客 `POST /plan` 南昌 2 天 历史+夜游 2027-01-01 | ✅ 6 景点（2 天），4 段高德路线（amapSegments=4，fallback=0），2 天天气（多云/阴，8℃……），当天活动 2+1 个（烟花秀/灯光秀/特展），人均门票 50 元在预算内 |
| 同意图改偏好顺序再调 | ✅ `cacheHit:true`，mode=cache |
| 保存→公开→抄→详情→我的 | ✅ planNo 正确，useCount+1；未登录保存/我的 401 |
| 知识库新增 → 导游讲解 spot1 有词 / spot2 无词 | ✅ source=knowledge / none |
| 反馈（赞/踩）→ 情感 | ✅ POSITIVE / NEGATIVE；运营简报负数样本「景点太挤了，很失望」 |
| 指标 | ✅ total/cacheHitRate 37.5%/avgLatency 492ms/byScene/byModel 正常 |
| 清缓存 | ✅ cleared=1 |
| 权限 | ✅ 普通用户调 admin/metrics 403；游客 401 |
| trip.html / 门户卡片 | ✅ 200，JS 语法校验通过 |

## 11. 踩坑记录
1. `tour-ai` 忘了引 `spring-cloud-starter-loadbalancer` → Feign 用服务名启动报 `No Feign Client for loadBalancing defined`（order/content 踩过同样坑，README 已记；以后每个新用 Feign 的服务都要加）。
2. PowerShell `Start-Process` 不继承 User 级环境变量 → `AMAP_KEY`/`WX_*` 为空，AI 降级到 fallback。已在 `start-all.ps1` 开头把 User/Machine 级环境变量导入进程。
3. `stop-all.ps1` 只匹配 `*tour-platform*target*`，对 bash 手工用相对路径启动的进程不生效 → 增加匹配 `*tour-*-1.0.0-SNAPSHOT.jar*`。
4. 资源活动接口 `from/to` 要 `yyyy-MM-dd`（不是带时间的格式）。
5. 门票预算按"去的景区"去重取最低价（同一景区多个景点不重复买票）。
