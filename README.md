# XianYumBase

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.16-brightgreen)
![Vue](https://img.shields.io/badge/Vue-3.5-42b883)
![uni-app](https://img.shields.io/badge/uni--app-Vue%203-2b9939)
![License](https://img.shields.io/badge/License-MIT-blue)

XianYum 全栈平台，由 Spring Boot 后端、Vue 3 PC 管理端与 uni-app 移动端组成，覆盖统一认证、权限管理、消息中心、定时任务、MQTT 设备接入、远程代理、AI 能力及多种扩展业务，可同时满足 PC 后台运维与移动端日常使用。

## 项目组成

| 子项目 | 技术栈 | 说明 | 默认地址 |
| --- | --- | --- | --- |
| [XianYumApi](XianYumApi) | Java 21 · Spring Boot 3.5 · Maven 多模块 | 后端服务，提供 REST API、认证鉴权、消息、调度、MQTT、代理等能力 | http://localhost:9190 |
| [XianYumVue](XianYumVue) | Vue 3 · Vite 6 · Element Plus · Pinia | PC 管理端，动态路由与权限菜单，图表化数据展示 | http://localhost |
| [XianYumApp](XianYumApp) | uni-app · Vue 3 · Vuex 4 · Wot UI | 移动端，支持 App / H5 / 微信小程序 | 由 HBuilderX 运行 |

## 功能特性

### 平台核心

- **统一认证与安全**：账号密码登录、图形验证码（tianai-captcha）、二维码扫码登录、QQ / 支付宝 / Gitee 三方登录、Sa-Token 会话管理、API Key 鉴权、数据权限、业务锁与操作日志。
- **系统管理**：用户、角色、菜单、字典、系统参数、ApiKey、在线用户、服务监控、文件上传（x-file-storage + 七牛云 Kodo）。
- **消息中心**：事件定义、渠道账号、通知组、人工发送、投递记录、发送统计与 C 端站内消息；支持邮件、短信、App 推送、企业微信、微信公众号、钉钉 / 飞书 / 微信群机器人等渠道。
- **定时任务**：基于 Quartz 的任务在线维护、Cron 表达式配置、执行日志与异常通知。
- **MQTT 物联网**：内置 Moquette Broker（默认 9102 端口），支持智能鱼缸等设备接入与数据展示。
- **远程代理**：客户端管理、代理配置下发、上下线通知、流量与代理日志、SSL 支持。
- **AI 能力**：通过 Spring AI 对接 OpenAI 兼容接口，提供模型列表、当前模型、Token 用量与调用日志统计。
- **扩展业务**：黄金金价、172 号卡、小刀数据采集、IP 归属地、OTP 网络验证、新能源车行驶记录与分析、主机与端口维护、缓存管理、APP 版本管理等。

### PC 管理端

- 动态路由与按钮级权限控制，字典标签、分页查询、导入导出、文件上传等通用组件。
- 首页仪表盘与 ECharts 图表（折线图、饼图、K 线等），支持金价、行驶记录等数据可视化。
- 标签页导航、主题切换、全屏、消息铃铛、个人中心等后台交互能力。

### 移动端

- TabBar：首页 / 工作台 / 我的；登录、注册与协议页。
- 个人中心：资料编辑、头像、修改密码、应用设置、三方授权、分享 APP、常见问题、关于我们。
- 运维工具：在线用户、操作日志、服务监控、定时任务与调度日志、缓存管理、ApiKey 管理、OTP 网络验证器、AI 统计。
- 业务页面：智能鱼缸、行驶记录 / 报表 / 行程详情 / 车辆信息、Markdown 浏览、APP 版本更新。

## 技术栈

| 层级 | 主要技术 |
| --- | --- |
| 后端 | Java 21、Spring Boot 3.5.16、Undertow、Sa-Token 1.46.0、MyBatis-Plus 3.5.19、dynamic-datasource 4.6.0、MySQL 8 + Druid 1.2.28、Redis + Redisson 3.52.0、Quartz 2.5.2、Moquette 0.17、springdoc-openapi 2.9.1、Hutool 5.8.48、EasyExcel 4.0.3、Spring AI 1.0.0-M6、tianai-captcha 1.5.6、x-file-storage 2.3.0、CosId 2.15.2、OSHI 7.8.2、p6spy 1.12.1、Lombok |
| PC 管理端 | Vue 3.5、Vite 6、Element Plus 2.14、Pinia 3、Vue Router 4.5、Axios、ECharts 6.1、Quill 2、Sass、ESLint 9 |
| 移动端 | uni-app（Vue 3）、Vuex 4、Wot UI、uni-ui、uCharts、OTPAuth |

## 项目结构

```text
XianYumBase
├── XianYumApi                      # 后端（Spring Boot 多模块）
│   ├── xianyum-common            # 公共模块：实体、工具、注解、枚举、异常、通用配置
│   ├── xianyum-framework         # 框架模块：Sa-Token、数据权限、操作日志切面、MyBatis-Plus、Redis、线程池、OpenAPI
│   ├── xianyum-system            # 系统模块：用户、角色、菜单、字典、参数、文件、三方登录、ApiKey
│   ├── xianyum-extension         # 扩展模块：AI、IP、金价、行驶记录、号卡、OTP、缓存、版本、主机维护
│   ├── xianyum-message           # 消息中心：事件、渠道账号、通知组、发送、投递、统计
│   ├── xianyum-sheduler          # 定时任务（Quartz）
│   ├── xianyum-mqtt              # MQTT Broker 与智能鱼缸
│   ├── xianyum-proxy             # 远程代理：客户端、配置、日志、SSL
│   ├── xianyum-starter           # 启动入口、全局配置与静态资源
│   ├── ipdb                      # IP 离线库
│   └── Dockerfile
├── XianYumVue                      # PC 管理端（Vue 3 + Vite）
│   ├── src/api                   # 接口定义
│   ├── src/views                 # 页面（system / monitor / job / message / extension / xianyu）
│   ├── src/components            # 通用组件
│   ├── src/layout                # 布局与主题
│   ├── src/router                # 路由与权限守卫
│   ├── src/store                 # Pinia 状态管理
│   └── vite.config.js
├── XianYumApp                      # 移动端（uni-app + Vue 3）
│   ├── pages                     # 页面（index / work / mine / ev-drive / iot / monitor / job / system / tools / common）
│   ├── api                       # 接口定义
│   ├── components                # 业务组件
│   ├── store                     # Vuex 状态管理
│   ├── utils                     # 请求、鉴权、字典、上传等工具
│   ├── uni_modules               # Wot UI、uni-ui、uCharts 等插件
│   ├── config.js                 # 全局接口地址配置
│   ├── pages.json
│   └── manifest.json             # 应用与各端打包配置
├── .github/workflows              # CI：触发云效流水线
├── LICENSE                        # MIT
└── README.md
```

## 环境要求

| 环境 | 版本要求 | 说明 |
| --- | --- | --- |
| JDK | 21 | 后端编译与运行 |
| Maven | 3.8+ | 后端构建 |
| MySQL | 8.0+ | 业务库（开发配置默认 `xianyum_dev`） |
| Redis | 6.0+ | 会话、缓存与分布式能力（Sa-Token 使用 `SET KEEPTTL`） |
| Node.js | >= 18.18.0 | PC 管理端构建 |
| npm | 随 Node.js 安装 | PC 管理端依赖管理 |
| HBuilderX | 最新版 | 移动端运行与打包 |

## 快速开始

### 1. 后端 XianYumApi

```bash
cd XianYumApi
mvn clean package -DskipTests
```

启动方式：

```bash
# 方式一：本地开发（使用 dev 配置）
mvn -pl xianyum-starter -am spring-boot:run -Dspring-boot.run.profiles=dev

# 方式二：运行打包产物
java -jar xianyum-starter/target/xianyum-api-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
```

> `application.yml` 默认激活 `prod`，仓库内仅提供 `application-dev.yml`。生产环境请通过外部配置或补充 `application-prod.yml` 提供数据库、Redis、密钥等配置；仓库未附带数据库初始化脚本，请按业务表结构初始化数据库。

启动后可访问：

| 入口 | 地址 |
| --- | --- |
| 后端服务 | http://localhost:9190 |
| 接口文档（Swagger UI） | http://localhost:9190/swagger-ui.html |
| Druid 监控 | http://localhost:9190/druid/login.html |
| 健康检查 | http://localhost:9190/actuator/health |
| MQTT Broker | mqtt://localhost:9102 |

常用环境变量（均提供本地占位默认值，生产环境必须覆盖）：

| 变量 | 说明 |
| --- | --- |
| `DB_USERNAME` / `DB_PASSWORD` | MySQL 账号与密码 |
| `REDIS_PASSWORD` | Redis 密码 |
| `QINIU_ACCESS_KEY` / `QINIU_SECRET_KEY` | 七牛云 Kodo 对象存储 |
| `MQTT_USERNAME` / `MQTT_PASSWORD` | MQTT Broker 账号与密码 |
| `OPENAI_API_KEY` | OpenAI 兼容服务密钥 |
| `MESSAGE_CRYPTO_KEY` | 消息渠道账号加密密钥（Base64 编码的 32 字节；启用后不可随意更换） |
| `QQ_CLIENT_ID` / `QQ_CLIENT_SECRET` | QQ 登录 |
| `ALI_APP_ID` / `ALI_APP_PRIVATE_KEY` / `ALI_ALIPAY_PUBLIC_KEY` | 支付宝登录 |
| `PROXY_KEYSTORE_PASSWORD` / `PROXY_KEYMANAGER_PASSWORD` | 代理 SSL 证书密码 |
| `DRUID_PASSWORD` | Druid 控制台密码 |

### 2. PC 管理端 XianYumVue

```bash
cd XianYumVue
npm install
npm run dev
```

开发服务默认监听 `http://localhost`（80 端口），并将 `/api` 代理到 `http://localhost:9190`。可在 `.env.development` 中调整：

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `VITE_APP_TITLE` | XianYum平台 | 页面标题 |
| `VITE_APP_BASE_API` | `/api` | 请求前缀 |
| `VITE_APP_PROXY_TARGET` | `http://localhost:9190` | 开发代理目标 |
| `port` | `80` | 开发服务端口 |

生产构建：

```bash
npm run build:prod   # 产物输出到 dist/
```

其他命令：`npm run build:stage`（预发布）、`npm run preview`、`npm run lint` / `npm run lint:fix`。

### 3. 移动端 XianYumApp

1. 使用 HBuilderX 导入 `XianYumApp` 目录。
2. 修改 [config.js](XianYumApp/config.js) 中的 `baseUrl` 为后端地址（默认 `https://base.xianyum.cn/api`）。
3. 运行到浏览器 / Android / iOS / 微信小程序；小程序 AppID、QQ 与高德 SDK 等配置见 [manifest.json](XianYumApp/manifest.json)。
4. 打包发布前同步修改 `manifest.json` 中的 `versionName` 与 `versionCode`。

移动端基于 uni-app（Vue 3）+ Vuex 4，组件库为 Wot UI 与 uni-ui，图表使用 uCharts，页面路由与 TabBar 见 [pages.json](XianYumApp/pages.json)。

## 接口约定

各业务模块使用统一路径前缀：

| 模块 | 前缀 |
| --- | --- |
| 登录 / 认证 | `/login`、`/logout`、`/captcha/**`、`/login/qrcode/**` |
| 系统管理 | `/xym-system/v1/**` |
| 扩展业务 | `/xym-extension/v1/**` |
| 消息中心 | `/xym-message/v1/**` |
| 定时任务 | `/xym-sheduler/v1/**` |
| 远程代理 | `/xym-proxy/v1/**` |
| MQTT | `/xianyum-mqtt/v1/**` |

- 登录后请求头携带：`Authorization: Bearer <token>`；开放接口可通过 `apikey` 请求头鉴权。
- 统一响应结构：

```json
{
  "code": 200,
  "msg": "success",
  "data": {},
  "traceId": "..."
}
```

- 在线接口文档按模块分组：`system`、`extension`、`message`、`mqtt`、`proxy`、`sheduler`。

## 部署

### 后端 Docker

```bash
cd XianYumApi
mvn clean package -DskipTests
docker build -t xianyum-api:3.0.0 .
docker run -d --name xianyum-api -p 9190:9190 \
  -e DB_USERNAME=root -e DB_PASSWORD=****** -e REDIS_PASSWORD=****** \
  xianyum-api:3.0.0
```

镜像基于 JDK 21，暴露 `9190` 端口，JVM 参数与工作目录见 [Dockerfile](XianYumApi/Dockerfile)。

### PC 端 Nginx

```nginx
server {
    listen 80;
    server_name base.xianyum.cn;

    root /usr/share/nginx/html;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
    }

    location /api/ {
        proxy_pass http://127.0.0.1:9190/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    }
}
```

> 前端以 `/api` 作为请求前缀，代理时需去掉该前缀（后端接口根路径不包含 `/api`）。

### CI/CD

根目录 [trigger-yunxiao.yml](.github/workflows/trigger-yunxiao.yml) 监听 `push` 事件：当提交信息包含 `@yunxiao` 或 `@build` 时，调用云效（Yunxiao）流水线 Webhook（`YUNXIAO_WEBHOOK_URL`）触发构建与部署。

## 安全说明

- 所有密钥通过环境变量注入，请勿提交到代码仓库。
- 登录集成图形验证码与 Sa-Token 会话；接口支持权限注解、数据权限与 API Key 校验。
- `MESSAGE_CRYPTO_KEY` 用于消息渠道账号的 AES-256-GCM 加密，一旦启用请勿更换，否则历史密文无法解密。
- 生产部署建议启用 HTTPS，限制 Swagger / Druid 的访问范围，并定期轮换密钥与数据库口令。

## License

[MIT](LICENSE) © 2020 zhangwei

## 联系方式

- 作者：zhangwei
- 邮箱：80616059@qq.com
