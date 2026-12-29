# 智慧文旅平台（tour-platform）

> 一个 Spring Cloud Alibaba 微服务毕设项目：1 个网关 + 7 个业务服务 + 1 个公共模块。
> 环境里所有工具的位置、项目进度，见上一级目录的 `README-先看我.md`。

---

## 零、开工前先看两份文档

- **阶段清单与需求地图**（`docs\阶段清单与需求地图.md`）：现在做到哪、每个阶段做什么、提/改需求该动哪里
- **外部数据接入设计**（`docs\外部数据接入设计.md`）：高德地图、路线、天气等现实数据怎么接

## 一、架构一句话

```
浏览器 ──▶ tour-gateway (8080) ──▶ tour-user      (8101)
                                  tour-resource  (8102)
                                  tour-lodging   (8103)
                                  tour-order     (8104)
                                  tour-content   (8105)
                                  tour-marketing (8106)
                                  tour-ai        (8107)
                 所有服务都向 Nacos (18848) 注册/发现
```

| 模块 | 端口 | 干什么的 |
|---|---|---|
| `tour-common` | — | 公共代码：统一响应 Result、异常、工具类 |
| `tour-gateway` | 8080 | 大门：路由转发、鉴权、限流 |
| `tour-user` | 8101 | 用户、登录、权限 |
| `tour-resource` | 8102 | 景区的资源（景点、票种、库存） |
| `tour-lodging` | 8103 | 住宿、酒店 |
| `tour-order` | 8104 | 订单 |
| `tour-content` | 8105 | 内容、攻略、评论 |
| `tour-marketing` | 8106 | 营销、优惠 |
| `tour-ai` | 8107 | AI 相关 |

**Nacos** 是"服务名册 + 配置中心"：服务启动后去它那登记，别人按名字找它。用 Docker 跑在 18848 端口（原因见总 README）。

---

## 二、每天怎么启动（照着做就行）

### 最省事：直接双击（不用开命令行）

- **启动**：双击项目根目录的 `一键启动.bat` → 自动检查 MySQL / Redis → 起 Nacos → 起 8 个服务。
- **停止**：双击 `一键停止.bat` → 停 8 个服务 + Nacos 容器（MySQL / Redis 是 Windows 服务，不动）。

两个 bat 是纯英文（避免中文编码在 cmd 里乱码）。它们内部就是下面几条命令的合集。

### 手动版：打开 PowerShell（开始菜单搜 "PowerShell"），进入仓库目录：

```powershell
cd F:\DSHworkworkspace\tour-platform
```

### 第 1 步：MySQL 和 Redis（一般不用管）
MySQL（服务名 `MySQL80`）和 Redis（服务名 `Redis`）都是 Windows 服务、开机自启。确认一下就行：

```powershell
Get-Service MySQL80, Redis
```
两个都是 `Running` 就 OK。不是的话：`Start-Service MySQL80`（Redis 同理）。

### 第 2 步：启动 Nacos（会顺便把 Docker 拉起来）

```powershell
powershell -ExecutionPolicy Bypass -File scripts\start-nacos.ps1
```

等它输出 `[nacos] 就绪`。控制台：http://localhost:18848/nacos （账号 `nacos` / 密码 `nacos`）。

### 第 3 步：启动 8 个服务

```powershell
powershell -ExecutionPolicy Bypass -File scripts\start-all.ps1
```

它会先确认 Nacos 在跑，再用 JDK 17 的 javaw.exe 把 8 个 jar 在后台静默拉起（**不弹黑窗口**；脚本 1 秒内返回）。这些服务没有控制台窗口，标准输出被丢弃；要看启动日志可临时用 `java -jar` 手工前台跑一个。

### 第 4 步：验证

```powershell
curl.exe http://localhost:8080/api/v1/user/ping
```
返回统一格式的 JSON（code=0）就说明网关 → user 服务链路通了。
也可以打开 Nacos 控制台 → 服务列表，看 8 个服务是否都在。

### 停机

```powershell
powershell -ExecutionPolicy Bypass -File scripts\stop-all.ps1            # 只停 8 个 Java 服务
powershell -ExecutionPolicy Bypass -File scripts\stop-all.ps1 -WithNacos  # 连 Nacos 一起停
```
（Docker Desktop 想关就托盘右键退出。）

---

## 三、怎么改代码、怎么重新构建

**先改代码，再重新打包，再重启服务。**

1. **改代码**：用 IDEA 打开 `F:\DSHworkworkspace\tour-platform`（File → Open → 选这个文件夹）。
   - 如果你不会用 IDEA：用记事本 / VS Code 直接改对应的 `.java` 文件也行，文件位置见下。
2. **改完怎么找文件**：
   - 某个服务的代码在 `tour-xxx\src\main\java\...` 下；
   - 配置文件在 `tour-xxx\src\main\resources\application.yml`。
3. **重新构建**（改完代码必须做，否则运行的还是旧 jar）：

```powershell
cd F:\DSHworkworkspace\tour-platform
mvn -DskipTests package
```
> 需要 JDK 17。`JAVA_HOME` 已指向 17，正常不用改；如果报 Java 版本错，先执行：
> `$env:JAVA_HOME='C:\Users\wzc\Tools\JDK\jdk-17.0.21.1+2'`

4. **重启服务**：`stop-all.ps1` → `start-all.ps1`。

> 平时也可以只重启你改的那个服务，不用全部停：
> 先停：`Get-Process java | Stop-Process -Force`（或手动关那个最小化窗口），
> 再重新跑 `start-all.ps1`（它会跳过已在运行的？—— 目前不会判断，简单起见按上面整套重启最稳）。

---

## 四、数据库常用命令

```powershell
# 用开发账号登录看库
mysql -utour -pTour@2026 -e "show databases;"
# 看某个库的表
mysql -utour -pTour@2026 -e "show tables from tour_user;"
```

- 8 个业务库：`tour_admin / tour_ai / tour_content / tour_lodging / tour_marketing / tour_order / tour_resource / tour_user`
- 建库脚本：`sql\01-schema-init.sql`（可重复执行）
- 账号授权脚本：`scripts\init-db.sql`
- **目前只建了库、还没建表**，表从 M1 开始加。

---

## 五、目录结构

```
tour-platform\
├─ tour-common\        公共模块
├─ tour-gateway\       网关 (8080)
├─ tour-user\          用户服务 (8101)
├─ tour-resource\      资源服务 (8102)
├─ tour-lodging\       住宿服务 (8103)
├─ tour-order\         订单服务 (8104)
├─ tour-content\       内容服务 (8105)
├─ tour-marketing\     营销服务 (8106)
├─ tour-ai\            AI 服务 (8107)
├─ docs\               接口契约、学习卡片、结构讲解
├─ sql\                建库脚本
├─ scripts\            启动/停止脚本（start-nacos / start-all / stop-all）
└─ logs\               运行日志（git 忽略）
```

---

## 六、常见问题

- **启动报连不上 Nacos**：先确认 Nacos 起了（`start-nacos.ps1`），再确认端口是 18848（不是 8848）。
- **提示端口被占用**：多半是上一次的服务没停干净，跑 `scripts\stop-all.ps1` 再启。
- **`mvn` 报 Java 版本不对**：本项目要 JDK 17，确认 `echo $env:JAVA_HOME` 指向 `C:\Users\wzc\Tools\JDK\jdk-17.0.21.1+2`。
- **拉 Docker 镜像超时**：Docker Hub 直连不通，用 `docker.m.daocloud.io/` 开头的镜像地址。
- **内存不够**（8 个 JVM 约 1.8GB）：不用全开时，只开你要测的那几个服务 + 网关。`start-all.ps1` 给每个服务的堆上限是 `-Xmx384m`。
- **脚本里的中文**：`scripts\*.ps1` 文件必须带 UTF-8 BOM，否则 Windows 自带的 PowerShell 5.1 会把中文按 GBK 读，报 `Missing closing '}'`。改脚本时注意别把 BOM 弄丢。`.bat` 保持纯英文最稳。
- **Docker Desktop 的 `vmmemWSL` 内存**：这是 WSL2 虚拟机的预留内存（上限由 `C:\Users\wzc\.wslconfig` 的 `memory=5GB` 决定，会慢慢涨到上限、不主动还）。不用 Nacos 时双击 `一键停止.bat` 或退出 Docker Desktop 可释放；`wsl --shutdown` 也能立刻回收。
