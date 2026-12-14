# 部署与验收

[简体中文 README](../README.zh-CN.md) · [English README](../README.md) · [图文功能手册](FEATURES.md)

## 1. 运行环境

- 后端为 Spring Boot 3.2.5、多模块 Maven 项目；Java 17 或更高版本，MySQL 8、Redis。
- 运营后台依赖 Vite 5，建议选择能运行该版本的 Node.js 环境（例如 Node.js 22），按锁文件运行 `npm ci`。
- 学习端通过 HBuilderX 运行到浏览器；在 `kidslearn-app` 安装锁定依赖。App、小程序需要相应 SDK、平台配置和真机验收，不能把 H5 截图视为安装包或发布凭据。

## 2. 准备数据库

当前 Git 检出没有完整、可复现的空库初始化脚本。先通过项目所有者取得**脱敏的开发库结构、必需基础数据，以及与版本匹配的迁移**；不要复制生产账号、手机号、订单或密钥。

早期 README 提到的 `docs/db/migrations/2026-05-24-admin-role-permissions.sql` 在当前检出不存在。不要照旧路径执行，也不要把历史升级 SQL 当作空库初始化。对照现有结构检查后台角色的 `admin_role.permissions` 及当前登录、学习与运营模块所需字段。升级共享库需要备份和单独审批。

建议 API 独享开发库及本地 Redis 实例；测试注册、改密、支付、删除、AI 调用都在隔离环境进行。

## 3. 后端

以下是独立开发环境示例，从仓库根目录执行；先在本机准备所需变量和数据库，不要把凭据写进命令记录或提交到 Git。

```bash
cd kidslearn-server
export SPRING_PROFILES_ACTIVE=dev
export KL_DB_URL='jdbc:mysql://127.0.0.1:3306/kids_learn?serverTimezone=Asia/Shanghai'
export KL_DB_USERNAME='kidslearn_local'
# 另行给当前进程注入 KL_DB_PASSWORD、JWT_SECRET；必要时注入 REDIS_PASSWORD。
export REDIS_HOST=127.0.0.1
mvn -pl kidslearn-api -am -DskipTests package
java -jar kidslearn-api/target/kidslearn-api-1.0.0.jar --server.address=127.0.0.1
```

以 Maven 的实际产物文件名为准。API 默认端口 `19084`，业务接口前缀 `/api/v1`，实时通信入口 `/ws/realtime`。生产须使用 `prod`、强随机 `JWT_SECRET`、实际 Redis 和数据库凭据；源配置读取的是 **`KL_DB_URL`、`KL_DB_USERNAME`、`KL_DB_PASSWORD`**，不是早期 README 里的 `DB_*`。按部署环境配置 HTTPS、代理、跨域和 WebSocket 转发；不要使用开发默认值。

AI 服务商配置在运营控制台维护。短信、支付回调、SSO 和文件/音频服务需要各自的授权配置；开发模拟短信不会发到手机。不要把验证码、明文密钥或测试用户真实信息写入日志和文档。

## 4. 运营后台

```bash
cd kidslearn-ui
npm ci
npm run dev -- --host 127.0.0.1
# 验证类型及构建
npm run test
npm run build
```

默认打开 `http://127.0.0.1:9084`。开发代理把 `/api` 指向 `http://localhost:19084`；必要时显式设置 `VITE_API_TARGET`。生产静态部署要同时配置路由回退和 API 代理。请使用开发环境管理员账号，不要借用生产管理员会话。

## 5. 学习端 H5

```bash
cd kidslearn-app
npm ci
npm test
```

用 HBuilderX 打开 `kidslearn-app`，选择「运行到浏览器」。在 Git 忽略的本地开发配置中设置 `VITE_API_BASE_URL=http://localhost:19084/api/v1`，并核对实际开发端口和后端允许的来源；修改环境变量后重启开发服务。H5 上仍应验证注册/登录、年级、学习进度与权限，手机浏览器和 App 是不同验收目标。

## 6. 验收清单

| 范围 | 推荐验收 | 本次文档证据 |
| --- | --- | --- |
| 学习端 H5 | 登录 → 选年级 → 选学科 → 进入关卡 → 答题 → 结算；再看签到和历史 | 前端真实渲染，使用模拟账号及 API；涉及后端写入的截图不依赖生产 |
| 运营 Web | 编辑/审核角色进权限页面，验证无权限提示；普通账号不得进入管理功能 | 运营界面截图来自开发浏览器验收，演示角色和数据 |
| API 与数据库 | 在独立 MySQL/Redis 上执行后端测试和迁移验证 | 未在本次文档任务启新库或改库 |
| 原生 App、小程序及外部服务 | 真机、语音、支付、短信和 SSO 分开验收 | 未验证，不作上线承诺 |

后端测试可在隔离环境执行 `cd kidslearn-server && mvn -pl kidslearn-api -am test`。截图只证明显示效果，不等于真实身份认证、计分结算或外部集成可用。
