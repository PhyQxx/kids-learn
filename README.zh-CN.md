<div align="center">
  <img src="docs/screenshots/planet-mark.svg" width="76" height="76" alt="趣学星球标识">

  <h1>趣学星球 · KidsLearn Planet</h1>
  <p>把答题闯关、虚拟宠物和成就收藏带进学习日常，另设独立运营控制台。</p>
  <p><a href="README.md">English</a> · 简体中文</p>
  <p>
    <img alt="学习端：Uni-app 与 Vue 3" src="https://img.shields.io/badge/Learner-Uni--app%20%2B%20Vue%203-258B78">
    <img alt="运营后台：Vue 3 与 Vite 5" src="https://img.shields.io/badge/Console-Vue%203%20%2B%20Vite%205-355DC1">
    <img alt="接口：Spring Boot 3.2 与 Java 17" src="https://img.shields.io/badge/API-Spring%20Boot%203.2%20%2B%20Java%2017-43744A">
  </p>
  <p><a href="docs/FEATURES.md">图文功能手册</a> · <a href="docs/SETUP.md">部署与验收</a></p>
</div>

![趣学星球学习端首页，实际 H5 界面使用演示数据](docs/screenshots/workspace.png)

## 项目概览

趣学星球将按年级匹配的学习内容、宠物养成和成就收藏放在同一学习端。学习端主要面向横屏平板，也支持窄屏浏览器布局；题库编辑和运营通过权限独立的 Web 控制台完成。

## 功能亮点

- **学科闯关与专项练习**：选择学科、查看关卡和星级，完成练习、观看已配置的视频课程，并从错题本复习。
- **签到与成长**：查看每日任务和连签奖励，养成宠物，收集成就、称号和贴纸。
- **排行榜与挑战**：查看排名、参与可用挑战，赛季和活动以实际配置为准。
- **运营控制台**：维护年级、题库、关卡和审核队列，也可管理激励、挑战、订单、用户权限和平台设置。

## 截图与文档

- [学习端答题](docs/screenshots/learner-quiz.png) · [窄屏 H5 关卡列表](docs/screenshots/learner-levels-mobile.png) · [运营控制台首页](docs/screenshots/admin-dashboard.png)
- [图文功能手册](docs/FEATURES.md) · [从源码运行、配置和验收](docs/SETUP.md)

截图来自实际运行的 Web/H5 前端，数据由测试夹具提供，不代表真机、生产数据或第三方服务已验收。

## 项目结构

| 目录 | 技术与用途 |
| --- | --- |
| `kidslearn-app/` | Uni-app、Vue 3、图鸟 UI，学习端 |
| `kidslearn-ui/` | Vue 3、TypeScript、Vite 5、Element Plus，运营控制台 |
| `kidslearn-server/` | Java 17、Spring Boot 3.2、MyBatis-Plus、MySQL 和 Redis，业务服务 |
| `docs/` | 图文手册、部署说明与实际浏览器截图 |

## 从源码运行

先阅读[部署与验收](docs/SETUP.md)。当前检出的仓库**没有已验证可用于空库的一键初始化脚本**。

- 学习端：在 `kidslearn-app` 安装依赖，在 HBuilderX 中打开并运行到浏览器。端口由 HBuilderX 分配，本轮验收使用 `5173`。
- 运营控制台：在 `kidslearn-ui` 运行 `npm ci` 和 `npm run dev -- --host 127.0.0.1`，默认 `9084`。
- 后端：准备独立的 MySQL 和 Redis 后，启动打包后的 API，默认 `19084`。

## 许可

私有项目，保留所有权利。
