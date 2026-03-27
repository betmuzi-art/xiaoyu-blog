# 前端架构重构脚本
# 采用模块化视图 + 业务组件就近原则

Write-Host "开始前端架构重构..." -ForegroundColor Green

$srcPath = "src"

# 1. 创建新的目录结构
Write-Host "`n创建新的目录结构..." -ForegroundColor Yellow

# API 模块化目录
$apiDirs = @(
    "$srcPath/api/auth",
    "$srcPath/api/content",
    "$srcPath/api/user",
    "$srcPath/api/chat",
    "$srcPath/api/social",
    "$srcPath/api/system"
)

# Views 模块化目录
$viewDirs = @(
    "$srcPath/views/auth",
    "$srcPath/views/home",
    "$srcPath/views/content/components",
    "$srcPath/views/user/components",
    "$srcPath/views/chat/components",
    "$srcPath/views/message/components",
    "$srcPath/views/error"
)

# Components 业务组件目录
$componentDirs = @(
    "$srcPath/components/business"
)

# Router 模块化目录
$routerDirs = @(
    "$srcPath/router/modules"
)

foreach ($dir in ($apiDirs + $viewDirs + $componentDirs + $routerDirs)) {
    if (-not (Test-Path $dir)) {
        New-Item -ItemType Directory -Path $dir -Force | Out-Null
        Write-Host "  创建: $dir" -ForegroundColor Gray
    }
}

Write-Host "目录结构创建完成!" -ForegroundColor Green

# 2. 迁移 API 文件
Write-Host "`n迁移 API 文件..." -ForegroundColor Yellow

$apiMigrations = @{
    # Auth 模块
    "auth.ts" = "auth/auth.ts"
    
    # Content 模块
    "article.ts" = "content/article.ts"
    "article-category.ts" = "content/article-category.ts"
    "article-comment.ts" = "content/article-comment.ts"
    "category.ts" = "content/category.ts"
    "column.ts" = "content/column.ts"
    "tag.ts" = "content/tag.ts"
    
    # User 模块
    "user.ts" = "user/user.ts"
    "user-level.ts" = "user/user-level.ts"
    "check-in.ts" = "user/check-in.ts"
    "wallet.ts" = "user/wallet.ts"
    
    # Chat 模块
    "chat.ts" = "chat/chat.ts"
    "group.ts" = "chat/group.ts"
    
    # Social 模块
    "friend.ts" = "social/friend.ts"
    "comment.ts" = "social/comment.ts"
    "message.ts" = "social/message.ts"
    
    # System 模块
    "file.ts" = "system/file.ts"
    "notification.ts" = "system/notification.ts"
}

foreach ($file in $apiMigrations.Keys) {
    $source = "$srcPath/api/$file"
    $dest = "$srcPath/api/$($apiMigrations[$file])"
    
    if (Test-Path $source) {
        Copy-Item $source $dest -Force
        Write-Host "  迁移: $file -> $($apiMigrations[$file])" -ForegroundColor Gray
    }
}

# 3. 迁移 Views 文件
Write-Host "`n迁移 Views 文件..." -ForegroundColor Yellow

$viewMigrations = @{
    # Auth
    "Login.vue" = "auth/Login.vue"
    
    # Home
    "Home.vue" = "home/Home.vue"
    "About.vue" = "home/About.vue"
    
    # Content
    "Blog.vue" = "content/Blog.vue"
    "ArticleDetail.vue" = "content/ArticleDetail.vue"
    "ColumnDetail.vue" = "content/ColumnDetail.vue"
    
    # User
    "Profile.vue" = "user/Profile.vue"
    "UserProfile.vue" = "user/UserProfile.vue"
    "MyPosts.vue" = "user/MyPosts.vue"
    "MyLikes.vue" = "user/MyLikes.vue"
    
    # Chat
    "Chat.vue" = "chat/Chat.vue"
    
    # Message
    "MessageDetail.vue" = "message/MessageDetail.vue"
    
    # Error
    "403.vue" = "error/403.vue"
    "NotFound.vue" = "error/NotFound.vue"
}

foreach ($file in $viewMigrations.Keys) {
    $source = "$srcPath/views/$file"
    $dest = "$srcPath/views/$($viewMigrations[$file])"
    
    if (Test-Path $source) {
        Copy-Item $source $dest -Force
        Write-Host "  迁移: $file -> $($viewMigrations[$file])" -ForegroundColor Gray
    }
}

# 4. 迁移组件到对应的 views/components
Write-Host "`n迁移业务组件到对应模块..." -ForegroundColor Yellow

# Content 模块组件
$contentComponents = @(
    "blog/ArticleCard.vue",
    "blog/ArticleCardSkeleton.vue",
    "blog/ArticleCategoryFilter.vue",
    "blog/ArticleCategorySelector.vue",
    "blog/ArticleToc.vue",
    "blog/AuthorLink.vue",
    "blog/BlogSearchPublish.vue",
    "blog/BlogUserCard.vue",
    "blog/CategoryTag.vue",
    "blog/CheckInCard.vue",
    "blog/ColumnCard.vue",
    "blog/ColumnCardSkeleton.vue",
    "blog/FeaturedArticleCarousel.vue",
    "blog/FeaturedArticleSkeleton.vue",
    "blog/ReadingProgress.vue",
    "blog/RecommendedArticles.vue",
    "blog/AnnouncementCard.vue"
)

foreach ($comp in $contentComponents) {
    $source = "$srcPath/components/$comp"
    $fileName = Split-Path $comp -Leaf
    $dest = "$srcPath/views/content/components/$fileName"
    
    if (Test-Path $source) {
        Copy-Item $source $dest -Force
        Write-Host "  迁移: $comp -> content/components/$fileName" -ForegroundColor Gray
    }
}

# Chat 模块组件
$chatComponents = @(
    "chat/ChatHeader.vue",
    "chat/ChatInput.vue",
    "chat/ChatList.vue",
    "chat/ChatMessages.vue",
    "chat/ChatSidebar.vue",
    "chat/MessageBubble.vue"
)

foreach ($comp in $chatComponents) {
    $source = "$srcPath/components/$comp"
    $fileName = Split-Path $comp -Leaf
    $dest = "$srcPath/views/chat/components/$fileName"
    
    if (Test-Path $source) {
        Copy-Item $source $dest -Force
        Write-Host "  迁移: $comp -> chat/components/$fileName" -ForegroundColor Gray
    }
}

# User 模块组件
$userComponents = @(
    "profile/BlogArticleCard.vue",
    "profile/BlogColumnCard.vue",
    "profile/ProfileHeader.vue",
    "profile/UserInfoSidebar.vue",
    "profile/UserStatsCard.vue"
)

foreach ($comp in $userComponents) {
    $source = "$srcPath/components/$comp"
    $fileName = Split-Path $comp -Leaf
    $dest = "$srcPath/views/user/components/$fileName"
    
    if (Test-Path $source) {
        Copy-Item $source $dest -Force
        Write-Host "  迁移: $comp -> user/components/$fileName" -ForegroundColor Gray
    }
}

# Message 模块组件
$messageComponents = @(
    "message/MessageCard.vue",
    "message/MessageCardSkeleton.vue",
    "message/MessageGrid.vue"
)

foreach ($comp in $messageComponents) {
    $source = "$srcPath/components/$comp"
    $fileName = Split-Path $comp -Leaf
    $dest = "$srcPath/views/message/components/$fileName"
    
    if (Test-Path $source) {
        Copy-Item $source $dest -Force
        Write-Host "  迁移: $comp -> message/components/$fileName" -ForegroundColor Gray
    }
}

# Comment 组件（跨模块使用，移到 business）
$commentComponents = @(
    "comment/CommentInput.vue",
    "comment/CommentList.vue"
)

foreach ($comp in $commentComponents) {
    $source = "$srcPath/components/$comp"
    $fileName = Split-Path $comp -Leaf
    $dest = "$srcPath/components/business/$fileName"
    
    if (Test-Path $source) {
        Copy-Item $source $dest -Force
        Write-Host "  迁移: $comp -> business/$fileName" -ForegroundColor Gray
    }
}

# Sidebar 组件（跨模块使用，移到 business）
$sidebarComponents = @(
    "sidebar/HotRankingSidebar.vue",
    "sidebar/LatestCommentsSidebar.vue"
)

foreach ($comp in $sidebarComponents) {
    $source = "$srcPath/components/$comp"
    $fileName = Split-Path $comp -Leaf
    $dest = "$srcPath/components/business/$fileName"
    
    if (Test-Path $source) {
        Copy-Item $source $dest -Force
        Write-Host "  迁移: $comp -> business/$fileName" -ForegroundColor Gray
    }
}

Write-Host "`n重构完成! 请手动执行以下步骤:" -ForegroundColor Green
Write-Host "1. 更新所有文件中的导入路径" -ForegroundColor Cyan
Write-Host "2. 创建 router/modules 下的路由模块文件" -ForegroundColor Cyan
Write-Host "3. 更新 api/index.ts ��导出" -ForegroundColor Cyan
Write-Host "4. 测试所有页面功能" -ForegroundColor Cyan
Write-Host "5. 删除旧的文件和目录" -ForegroundColor Cyan
