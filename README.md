<div align="center">
  <img src="docs/screenshots/planet-mark.svg" width="76" height="76" alt="KidsLearn Planet mark">

  <h1>KidsLearn Planet</h1>
  <p>A playful learning world with level-based quizzes, virtual pets, and a separate operations console.</p>
  <p>English · <a href="README.zh-CN.md">简体中文</a></p>
  <p>
    <img alt="Learner client: Uni-app and Vue 3" src="https://img.shields.io/badge/Learner-Uni--app%20%2B%20Vue%203-258B78">
    <img alt="Console: Vue 3 and Vite 5" src="https://img.shields.io/badge/Console-Vue%203%20%2B%20Vite%205-355DC1">
    <img alt="API: Spring Boot 3.2 and Java 17" src="https://img.shields.io/badge/API-Spring%20Boot%203.2%20%2B%20Java%2017-43744A">
  </p>
  <p><a href="docs/FEATURES.md">Illustrated feature guide (中文)</a> · <a href="docs/SETUP.md">Setup and verification (中文)</a></p>
</div>

![Learner home in the running H5 frontend with synthetic data](docs/screenshots/workspace.png)

## Overview

KidsLearn Planet pairs grade-aware learning activities with a pet habitat and a collection of achievements. The learner client is designed for tablets, with a responsive browser layout. Content editors and operators use a separate web console with role-based permissions.

## Highlights

- **Learn and practise:** Choose a subject and level, earn stars, take practice quizzes, watch configured course videos, and revisit mistakes.
- **Build a daily routine:** Check in, follow your daily goals, care for a pet, and collect achievements and stickers.
- **Compare progress:** View rankings or join available challenges. Season and challenge availability depends on configuration.
- **Manage content and operations:** Maintain subjects, grades, levels, questions, and review queues; manage rewards, challenges, orders, accounts, and platform settings.

## Screenshots and guides

- [Learner quiz](docs/screenshots/learner-quiz.png) · [Responsive H5 level list](docs/screenshots/learner-levels-mobile.png) · [Operations console](docs/screenshots/admin-dashboard.png)
- [Illustrated feature guide](docs/FEATURES.md) · [Setup, deployment boundaries, and verification](docs/SETUP.md)

Screenshots show the actual browser frontends with synthetic API responses. They do not verify native clients, production data, or external providers.

## Project layout

| Location | Stack and role |
| --- | --- |
| `kidslearn-app/` | Uni-app, Vue 3 and Tuniao UI learner client |
| `kidslearn-ui/` | Vue 3, TypeScript, Vite 5 and Element Plus console |
| `kidslearn-server/` | Java 17 and Spring Boot 3.2 API, MyBatis-Plus, MySQL and Redis |
| `docs/` | Feature guide, setup and browser screenshots |

## Run from source

See [setup](docs/SETUP.md) before starting the API. This checkout **does not contain a verified clean-database bootstrap**.

- Learner H5: install dependencies in `kidslearn-app`, open it in HBuilderX, and run in a browser. The port is assigned by HBuilderX; local QA used `5173`.
- Console: run `npm ci` and `npm run dev -- --host 127.0.0.1` in `kidslearn-ui`; default port `9084`.
- API: configure an isolated MySQL database and Redis, then run the packaged API on `19084`.

## License

Private project. All rights reserved.
