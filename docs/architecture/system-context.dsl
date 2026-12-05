workspace "xiaoyu-blog-plus - System Context" "L1 当前状态：小羽博客社区系统的参与者、系统边界与外部依赖" {

    model {
        visitor = person "访客 / 注册用户" "访客可浏览公开内容；注册用户可创作、评论、聊天、签到与维护个人资料。"
        admin = person "管理员" "负责用户管理、角色权限、内容审核、存储与站点配置。"

        blog = softwareSystem "小羽博客社区系统" "基于 Spring Boot 3 与 Vue 3 的前后端分离博客社区，包含用户端、管理端与单一后端服务。" {
            tags "System"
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

        mediaSource = softwareSystem "外部媒体源 (inferred)" "媒体代理在配置为远程 URL 时转发外部视频或图片，具体地址未知。" {
            tags "External,Unknown"
        }

        visitor -> blog "浏览、互动、创作、聊天" "HTTPS / WebSocket"
        admin -> blog "后台管理与审核" "HTTPS"

        blog -> qq "OAuth 授权、获取用户信息" "HTTPS"
        blog -> wechat "OAuth 授权、获取用户信息" "HTTPS"
        blog -> wechatMp "扫码登录与公众号接口" "HTTPS"
        blog -> smtp "发送邮箱验证码" "SMTP"
        blog -> objectStorage "上传、读取、删除媒体对象" "HTTPS SDK"
        blog -> mediaSource "代理播放远程媒体（条件性）" "HTTPS"
    }

    views {
        systemContext blog "SystemContext" "L1 系统上下文（当前状态）" {
            include *
            autoLayout lr
        }

        styles {
            element "Person" {
                shape person
                background "#08427B"
                color "#FFFFFF"
            }
            element "System" {
                background "#1168BD"
                color "#FFFFFF"
            }
            element "External" {
                background "#8C8C8C"
                color "#FFFFFF"
            }
            element "Unknown" {
                background "#D6D6D6"
                color "#222222"
            }
        }
    }
}
