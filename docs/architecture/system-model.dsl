workspace "xiaoyu-blog-plus - Containers" "L2 当前状态：用户端、管理端、后端服务、MySQL、Redis 与文件存储" {

    model {
        visitor = person "访客 / 注册用户" "访客可浏览公开内容；注册用户可创作、评论、聊天、签到与维护个人资料。"
        admin = person "管理员" "负责用户管理、角色权限、内容审核、存储与站点配置。"

        blog = softwareSystem "小羽博客社区系统" "基于 Spring Boot 3 与 Vue 3 的前后端分离博客社区。" {

            userSpa = container "用户端 SPA" "博客浏览、文章创作、留言/说说/弹幕、聊天、相册与个人中心。" "Vue 3 + Vite + Pinia + Element Plus" {
                tags "WebApp"
            }

            adminSpa = container "管理端 SPA" "后台仪表盘、内容审核、用户/角色权限、字典、存储与站点配置。" "Vue 3 + Vite + Element Plus" {
                tags "WebApp"
            }

            api = container "后端服务" "REST API 与 WebSocket；10 个 Maven 模块（含启动模块）打包为单一 Spring Boot 进程，默认端口 8080。" "Java 17 + Spring Boot 3.5.10 + MyBatis-Plus + Sa-Token" {
                tags "Application"
            }

            mysql = container "业务数据库" "用户、内容、社区、聊天、钱包、RBAC 与系统配置；SQL 脚本包含 59 张表。" "MySQL 8.0" {
                tags "Database"
            }

            redis = container "Redis" "Sa-Token 会话、分布式限流、浏览计数、未读缓存、OAuth 临时码与邮件验证码。" "Redis 6+" {
                tags "Database"
            }

            uploads = container "本地上传目录" "uploads/ 静态资源目录；对象存储未启用时的文件落盘位置。" "File System" {
                tags "Database"
            }
        }

        qq = softwareSystem "QQ OAuth" "用于第三方登录与账号绑定。" {
            tags "External"
        }

        wechat = softwareSystem "微信开放平台" "用于微信扫码 OAuth 登录与绑定。" {
            tags "External"
        }

        wechatMp = softwareSystem "微信公众号平台" "用于公众号扫码登录及相关接口。" {
            tags "External"
        }

        smtp = softwareSystem "SMTP 邮件服务" "发送邮箱验证码。" {
            tags "External"
        }

        objectStorage = softwareSystem "对象存储" "阿里云 OSS、腾讯 COS 或七牛，按数据库配置动态选择。" {
            tags "External"
        }

        visitor -> userSpa "使用" "HTTPS"
        admin -> adminSpa "使用" "HTTPS"

        userSpa -> api "调用 REST 与 WebSocket" "HTTPS / WS"
        adminSpa -> api "调用 REST" "HTTPS"

        api -> mysql "读写业务数据" "JDBC / MyBatis-Plus"
        api -> redis "读写会话、缓存与计数" "Redis protocol"
        api -> uploads "读写上传文件" "File I/O"
        api -> objectStorage "上传、删除对象（动态存储配置）" "HTTPS SDK"
        api -> smtp "发送验证码邮件" "SMTP"
        api -> qq "OAuth 登录与绑定" "HTTPS"
        api -> wechat "OAuth 登录与绑定" "HTTPS"
        api -> wechatMp "扫码登录与公众号接口" "HTTPS"
    }

    views {
        container blog "Containers" "L2 容器视图（当前状态）" {
            include *
            autoLayout tb
        }

        styles {
            element "Person" {
                shape person
                background "#08427B"
                color "#FFFFFF"
            }
            element "WebApp" {
                background "#438DD5"
                color "#FFFFFF"
            }
            element "Application" {
                background "#1168BD"
                color "#FFFFFF"
            }
            element "Database" {
                shape cylinder
                background "#2E7D32"
                color "#FFFFFF"
            }
            element "External" {
                background "#8C8C8C"
                color "#FFFFFF"
            }
        }
    }
}
