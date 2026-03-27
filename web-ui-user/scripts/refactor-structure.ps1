# Frontend Architecture Refactoring Script
# Modular Views + Component Colocation Principle

Write-Host "Starting frontend architecture refactoring..." -ForegroundColor Green

$srcPath = "src"

# 1. Create new directory structure
Write-Host "`nCreating new directory structure..." -ForegroundColor Yellow

# API modular directories
$apiDirs = @(
    "$srcPath/api/auth",
    "$srcPath/api/content",
    "$srcPath/api/user",
    "$srcPath/api/chat",
    "$srcPath/api/social",
    "$srcPath/api/system"
)

# Views modular directories
$viewDirs = @(
    "$srcPath/views/auth",
    "$srcPath/views/home",
    "$srcPath/views/content/components",
    "$srcPath/views/user/components",
    "$srcPath/views/chat/components",
    "$srcPath/views/message/components",
    "$srcPath/views/error"
)

# Components business directory
$componentDirs = @(
    "$srcPath/components/business"
)

# Router modular directories
$routerDirs = @(
    "$srcPath/router/modules"
)

foreach ($dir in ($apiDirs + $viewDirs + $componentDirs + $routerDirs)) {
    if (-not (Test-Path $dir)) {
        New-Item -ItemType Directory -Path $dir -Force | Out-Null
        Write-Host "  Created: $dir" -ForegroundColor Gray
    }
}

Write-Host "Directory structure created!" -ForegroundColor Green

# 2. Migrate API files
Write-Host "`nMigrating API files..." -ForegroundColor Yellow

$apiMigrations = @{
    # Auth module
    "auth.ts" = "auth/auth.ts"
    
    # Content module
    "article.ts" = "content/article.ts"
    "article-category.ts" = "content/article-category.ts"
    "article-comment.ts" = "content/article-comment.ts"
    "category.ts" = "content/category.ts"
    "column.ts" = "content/column.ts"
    "tag.ts" = "content/tag.ts"
    
    # User module
    "user.ts" = "user/user.ts"
    "user-level.ts" = "user/user-level.ts"
    "check-in.ts" = "user/check-in.ts"
    "wallet.ts" = "user/wallet.ts"
    
    # Chat module
    "chat.ts" = "chat/chat.ts"
    "group.ts" = "chat/group.ts"
    
    # Social module
    "friend.ts" = "social/friend.ts"
    "comment.ts" = "social/comment.ts"
    "message.ts" = "social/message.ts"
    
    # System module
    "file.ts" = "system/file.ts"
    "notification.ts" = "system/notification.ts"
}

foreach ($file in $apiMigrations.Keys) {
    $source = "$srcPath/api/$file"
    $dest = "$srcPath/api/$($apiMigrations[$file])"
    
    if (Test-Path $source) {
        Copy-Item $source $dest -Force
        Write-Host "  Migrated: $file -> $($apiMigrations[$file])" -ForegroundColor Gray
    }
}

# 3. Migrate Views files
Write-Host "`nMigrating Views files..." -ForegroundColor Yellow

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
        Write-Host "  Migrated: $file -> $($viewMigrations[$file])" -ForegroundColor Gray
    }
}

# 4. Migrate components to corresponding views/components
Write-Host "`nMigrating business components to modules..." -ForegroundColor Yellow

# Content module components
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
        Write-Host "  Migrated: $comp -> content/components/$fileName" -ForegroundColor Gray
    }
}

# Chat module components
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
        Write-Host "  Migrated: $comp -> chat/components/$fileName" -ForegroundColor Gray
    }
}

# User module components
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
        Write-Host "  Migrated: $comp -> user/components/$fileName" -ForegroundColor Gray
    }
}

# Message module components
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
        Write-Host "  Migrated: $comp -> message/components/$fileName" -ForegroundColor Gray
    }
}

# Comment components (cross-module, move to business)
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
        Write-Host "  Migrated: $comp -> business/$fileName" -ForegroundColor Gray
    }
}

# Sidebar components (cross-module, move to business)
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
        Write-Host "  Migrated: $comp -> business/$fileName" -ForegroundColor Gray
    }
}

Write-Host "`nRefactoring completed!" -ForegroundColor Green
Write-Host "Next steps:" -ForegroundColor Cyan
Write-Host "1. Update import paths in all files" -ForegroundColor White
Write-Host "2. Create router module files" -ForegroundColor White
Write-Host "3. Update api/index.ts exports" -ForegroundColor White
Write-Host "4. Test all pages" -ForegroundColor White
Write-Host "5. Delete old files and directories" -ForegroundColor White
