<div align="center">
  <img src="./docs/logo.svg" alt="小羽博客 Logo" width="96" />
  <h1>小羽博客 xiaoyu-blog</h1>
  <p>基于 Spring Boot 3 与 Vue 3 构建的前后端分离博客社区系统</p>
  <p>博客内容 · 留言互动 · 专栏订阅 · 相册系统 · 即时通讯 · 后台管理</p>
  <p>
    <img src="https://img.shields.io/badge/Java-17-2ea44f?style=flat-square" alt="Java 17" />
    <img src="https://img.shields.io/badge/Spring%20Boot-3.5.10-6DB33F?style=flat-square&logo=springboot&logoColor=white" alt="Spring Boot 3.5.10" />
    <img src="https://img.shields.io/badge/Vue-3-42b883?style=flat-square&logo=vuedotjs&logoColor=white" alt="Vue 3" />
    <img src="https://img.shields.io/badge/MySQL-8.0-4479A1?style=flat-square&logo=mysql&logoColor=white" alt="MySQL 8.0" />
    <img src="https://img.shields.io/badge/Redis-6%2B-DC382D?style=flat-square&logo=redis&logoColor=white" alt="Redis 6+" />
    <img src="https://img.shields.io/badge/License-Source%20Available-blue?style=flat-square" alt="License Source Available" />
    <a href="https://www.apophiscode.com/sign-up?aff=I39t" target="_blank">
      <img src="https://img.shields.io/badge/Sponsored%20by-ApophisCode-6C5CE7?style=flat-square" alt="Sponsored by ApophisCode" />
    </a>
  </p>
  <p>
    <strong>演示站点：</strong>
    <a href="https://www.yuforum.cn/" target="_blank">https://www.yuforum.cn/</a>
  </p>
</div>

## 赞助支持

<div align="center">

  <a href="https://www.apophiscode.com/sign-up?aff=I39t" target="_blank">
    <img src="https://img.shields.io/badge/ApophisCode-AI%20%E6%A8%A1%E5%9E%8B%E9%A2%9D%E5%BA%A6%E6%94%AF%E6%8C%81-6C5CE7?style=for-the-badge&labelColor=1A1A2E" alt="ApophisCode · AI 模型额度支持" />
  </a>

  <br /><br />

  <h3>⚡ 首席赞助商</h3>

  <table>
    <tr>
      <td align="center" valign="middle" width="200">
        <h2>ApophisCode</h2>
        <sub>AI 模型算力 · 额度支持</sub>
      </td>
      <td align="left" valign="middle">
        <p>本项目的 AI 能力建设由 <strong>ApophisCode</strong> 提供模型额度支持：</p>
        <p>开发期的代码编写、代码审查与接口联调，上线后的内容摘要、语义检索与 RAG 问答推理，均由 ApophisCode 提供的模型额度支撑。</p>
      </td>
    </tr>
  </table>

</div>

---

一个基于 `Spring Boot 3`、`Vue 3`、`MySQL`、`Redis` 构建的前后端分离博客社区项目，包含博客内容发布、留言互动、说说动态、弹幕墙、相册、即时通讯、后台管理、权限控制等完整能力，适合作为个人博客、社区网站或学习型项目的基础工程。

## 项目简介

本项目采用前后端分离与多模块后端架构方式组织代码，兼顾业务扩展性与工程可维护性。

- 用户端支持博客浏览、专栏订阅、留言互动、相册访问、个人中心、即时通讯等功能
- 管理端支持用户管理、权限管理、内容审核、系统配置、字典管理、登录日志等功能
- 后端按业务域拆分模块，便于后续二次开发和功能扩展


## 功能特性

- 博客内容：文章、分类、专栏、版本历史、内容展示
- 社区互动：留言、评论、点赞、说说、弹幕墙
- 用户体系：注册登录、验证码、角色权限、个人中心
- 第三方登录：QQ、微信、微信公众号、邮箱验证码登录
- 即时通讯：好友关系、群组管理、消息通信、WebSocket 支持
- 相册系统：相册集管理、图片展示、可选密码访问
- 钱包体系：钱包管理、资产统计、交易记录
- 后台管理：用户、权限、字典、审核、系统配置、登录日志
- 文件存储：支持本地存储与阿里云 OSS


## 界面展示

<div align="center">
  <table>
    <tr>
      <td align="center" width="50%">
        <img src="./docs/img/用户端首页.png" alt="用户端首页展示" width="100%" />
        <p><strong>用户端首页</strong></p>
      </td>
      <td align="center" width="50%">
        <img src="./docs/img/相册页面.png" alt="相册页面展示" width="100%" />
        <p><strong>相册页面</strong></p>
      </td>
    </tr>
    <tr>
      <td align="center" width="50%">
        <img src="./docs/img/即时通讯.png" alt="即时通讯展示" width="100%" />
        <p><strong>即时通讯</strong></p>
      </td>
      <td align="center" width="50%">
        <img src="./docs/img/管理端页面.png" alt="管理端页面展示" width="100%" />
        <p><strong>管理端页面</strong></p>
      </td>
    </tr>
  </table>
</div>

## 技术栈

### 后端

- Java 17
- Spring Boot 3
- MyBatis-Plus
- Sa-Token
- MySQL
- Redis
- Redisson
- WebSocket

### 前端

- Vue 3
- Vite
- TypeScript
- Pinia
- Vue Router
- Element Plus
- ECharts
- Tailwind CSS

## 项目结构

```text
xiaoyu-blog
├─ sql/                         数据库脚本
├─ web-ui-admin/               管理后台前端
├─ web-ui-user/                用户端前端
├─ xiaoyu-common/              通用模块
├─ xiaoyu-framework/           框架核心模块
├─ xiaoyu-system/              系统业务模块
├─ xiaoyu-modules/             业务模块聚合
│  ├─ xiaoyu-user/             用户模块
│  ├─ xiaoyu-content/          内容模块
│  ├─ xiaoyu-message/          留言模块
│  ├─ xiaoyu-chat/             聊天模块
│  └─ xiaoyu-social/           社交模块
├─ xiaoyu-admin/               后台接口模块
└─ xiaoyu-server/              Spring Boot 启动模块
```

## 运行环境

建议使用以下环境版本：

- JDK 17
- Maven 3.9+
- Node.js 20+
- MySQL 8.0+
- Redis 6.0+

## 快速开始

### 1. 克隆项目

```bash
git clone https://gitee.com/muiza/xiaoyu-blog.git
cd xiaoyu-blog
```

### 2. 初始化数据库

将 [sql/xiaoyu-blog.sql](./sql/xiaoyu-blog.sql) 导入到本地 MySQL 数据库中，并创建名为 `xiaoyu-blog` 的数据库。

### 3. 配置后端

开发环境配置文件位于：

- [xiaoyu-server/src/main/resources/application.yml](./xiaoyu-server/src/main/resources/application.yml)
- [xiaoyu-server/src/main/resources/application-dev.yml](./xiaoyu-server/src/main/resources/application-dev.yml)

请根据你的本地环境修改以下配置：

- MySQL 连接地址、用户名、密码
- Redis 地址与密码

默认开发环境端口：

- 后端：`8080`
- 管理端前端：`3001`
- 用户端前端：默认通常为 `5173`

### 4. 启动后端

在项目根目录执行：

```bash
mvn -pl xiaoyu-server -am spring-boot:run
```

### 5. 启动管理端

```bash
cd web-ui-admin
npm install
npm run dev
```

### 6. 启动用户端

```bash
cd web-ui-user
npm install
npm run dev
```

## 默认代理说明

当前前端开发代理默认指向本地后端：

- 管理端代理到 `http://127.0.0.1:8080`
- 用户端代理到 `http://127.0.0.1:8080`

如需修改，请查看：

- [web-ui-admin/vite.config.ts](./web-ui-admin/vite.config.ts)
- [web-ui-user/vite.config.ts](./web-ui-user/vite.config.ts)

## 适用场景

- 个人博客系统
- 留言板社区
- 小型内容社区
- Java 全栈学习项目
- Vue 3 + Spring Boot 3 实战项目

## 交流反馈

- QQ 群：`1090823737`

## 贡献说明

欢迎提交 `Issue` 和 `Pull Request` 来帮助完善项目。

提交代码前建议：

- 保持提交内容聚焦，避免混入无关修改
- 优先补充必要的说明、注释或测试
- 对破坏性变更提前进行说明

## 致谢

感谢每一位访问、使用、反馈和参与改进这个项目的开发者。如果这个项目对你有帮助，欢迎在 Gitee 上点个 `Star` 支持一下。
