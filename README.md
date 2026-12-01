# 全渠道运营系统 MVP

基于 `req.md` 的第 1 期实现：Java 17 + Spring Boot + MySQL 8 的模块化单体，一个 jar 部署，Thymeleaf 服务端页面，无独立前端、Redis、消息队列或搜索服务。

## 已实现

- **core**：账号登录、管理员角色、MySQL 通用任务表、线程池抢占执行、幂等键、指数退避重试、数据库 cron 调度、审计日志、外部 API 限流/重试。
- **shopify**：商品主档、Admin API 全量同步、商品内容回写、带 HMAC 校验的商品 Webhook。
- **seo**：英文关键词库、目标页、排名/收录数据录入、多模型内容任务、审核后的产品页回写。
- **feed**：本地 Google Feed 规则体检、问题自动关闭、标题优化和异步全量扫描。
- **modelhub**：本地执行端注册、SHA-256 令牌散列、拉取式领任务、租约超时释放、版本与运行记录回传、自动评分、同分裁决、低分重跑、人工改选和模型成绩单。
- **qc**：违禁词一票否决、AI 套话扣分、与最近已发布内容的相似度检测、危险 HTML 拦截；审核和发布前再次检查，Shopify 回写使用 OWASP 白名单消毒后的 HTML。
- **页面**：总览、商品、SEO、任务看板、版本并排对比、单词级差异高亮、模型成绩单、执行端、任务、调度和审计。

## 环境要求

- JDK 17
- Maven 3.9+
- MySQL 8.0+（运行应用需要；纯单元测试不需要数据库）

## 配置与启动

1. 创建空数据库（默认连接串也会在账号有权限时自动创建）：

   ```sql
   CREATE DATABASE omnichannel_ops CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```

2. 配置环境变量。PowerShell 示例：

   ```powershell
   $env:DB_URL="jdbc:mysql://localhost:3306/omnichannel_ops?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
   $env:DB_USERNAME="root"
   $env:DB_PASSWORD="你的数据库密码"
   $env:ADMIN_PASSWORD="请设置强管理员密码"
   ```

3. 启动：

   ```powershell
   mvn spring-boot:run
   ```

   打开 `http://localhost:8080`。首次启动由 Flyway 建表；默认管理员用户名是 `admin`，密码来自 `ADMIN_PASSWORD`。首次启动未设置密码时会拒绝启动，不使用已知默认密码。已有账号后，修改该环境变量不会覆盖数据库中的密码。

也可打包后运行：

```powershell
mvn clean package
java -jar target/omnichannel-ops-0.1.0-SNAPSHOT.jar
```

### Shopify 联调

```powershell
$env:SHOPIFY_ENABLED="true"
$env:SHOPIFY_SHOP_DOMAIN="your-shop.myshopify.com"
$env:SHOPIFY_ACCESS_TOKEN="Admin API access token"
$env:SHOPIFY_API_VERSION="2024-10"
$env:SHOPIFY_WEBHOOK_SECRET="Webhook signing secret"
```

- 商品同步：`POST /api/products/sync` 或商品页按钮。
- 商品 Webhook：`POST /api/webhooks/shopify/products`。
- 只有 `PRODUCT_PAGE` 内容关联商品、自动/人工定稿并完成人工审核后，才能回写 Shopify。发布会进入持久化后台任务；崩溃恢复后的重复请求使用相同内容执行幂等 PUT，状态一致后才标记已发布。
- 两个初始调度默认停用。配置好外部平台后，可在 `schedule_config` 中启用；cron 是 UTC 的 Spring 六字段格式。

## 本地模型执行端

1. 在 **System → Local execution clients** 注册执行端。`modelName` 必须与创建内容任务时的模型 key 完全一致。原始令牌只显示一次，数据库只保存散列。
2. 执行端主动领取任务（无任务返回 `204`）：

   ```bash
   curl -X POST "http://localhost:8080/api/agent/jobs/claim" \
     -H "Authorization: Bearer 你的执行端令牌"
   ```

3. 使用返回的 `prompt` 在本地运行对应模型，然后回传：

   ```bash
   curl -X POST "http://localhost:8080/api/agent/jobs/JOB_ID/result" \
     -H "Authorization: Bearer 你的执行端令牌" \
     -H "Content-Type: application/json" \
     --data-binary '{"claimToken":"领取响应中的claimToken","body":"<h1>Generated English content</h1>","durationMs":1200,"tokenCount":800,"cost":0.01}'
   ```

服务器只监听拉取请求，不反向连接本地机器。回传必须同时携带领取响应中的 `claimToken`，按 job 幂等；租约过期后旧令牌失效，可由其他同模型执行端重新领取。

## 测试

```powershell
mvn test
mvn -Dtest=ScoringServiceTest test
mvn -Dtest=ScoringServiceTest#storesDimensionsAndSnapshot test
mvn clean verify
```

当前测试覆盖评分与快照、合规否决、重复检测、OWASP HTML 消毒、Feed 规则、Webhook 签名、任务幂等、过期 claim 防护、发布状态和差异对比。

应用启动后可执行真实冒烟测试（密码从文件读取，不出现在命令行）：

```powershell
java scripts/LiveSmokeTest.java http://127.0.0.1:8080 admin <管理员密码文件>
```

第四个可选参数是 Webhook 密钥文件；提供后还会测试无效签名拒绝、合法/重复 Webhook 和商品持久化。测试会创建以 `Smoke Test`、`Smoke Product` 和 `smoke-agent` 开头的数据。

## 模块边界

代码位于 `src/main/java/com/ops`：

- 各业务模块通过 service 调用协作，不直接修改其他模块的表。
- `core/job` 是唯一的内部异步任务入口；`MODEL_GENERATE` 只能由执行端领取，不会被内部 worker 执行。
- `modelhub` 拥有内容、版本、模型运行与评分聚合；`seo` 负责关键词和发布流程；`shopify` 独占商品主档。
- `web` 只负责服务端页面和表单适配。
- 数据库变更必须放在 `src/main/resources/db/migration`，JPA 使用 `validate`，不会自动改表。

## 尚未联调 / 后续范围

- Shopify HTTP 适配已实现，但没有账号凭据时无法验证真实 API 响应；API 版本可按账号要求配置。
- Search Console 当前通过排名录入 API 回流，尚未接入 Google OAuth 自动拉取。
- Feed 当前执行本地规则体检，尚未连接 Merchant Content API，也不会把本地“优化”当作平台已接受。
- 当前定稿使用可解释的自动启发式评分；裁判模型自动打分和事实核验仍需接入本地执行端。自动评分不能替代人工事实审核。
- Shopify 博客 Article 回写尚未实现；目前只回写产品页。
- `creative`、`geo`、`media`、`analytics` 属于第 2–4 期，按 `req.md` 的“不跨期抢跑”约束未实现。
