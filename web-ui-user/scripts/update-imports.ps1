# Update import paths after refactoring

Write-Host "Updating import paths..." -ForegroundColor Green

$srcPath = "src"

# Define path mappings
$pathMappings = @{
    # Views
    "@/views/Login.vue" = "@/views/auth/Login.vue"
    "@/views/Home.vue" = "@/views/home/Home.vue"
    "@/views/About.vue" = "@/views/home/About.vue"
    "@/views/Blog.vue" = "@/views/content/Blog.vue"
    "@/views/ArticleDetail.vue" = "@/views/content/ArticleDetail.vue"
    "@/views/ColumnDetail.vue" = "@/views/content/ColumnDetail.vue"
    "@/views/Profile.vue" = "@/views/user/Profile.vue"
    "@/views/UserProfile.vue" = "@/views/user/UserProfile.vue"
    "@/views/MyPosts.vue" = "@/views/user/MyPosts.vue"
    "@/views/MyLikes.vue" = "@/views/user/MyLikes.vue"
    "@/views/Chat.vue" = "@/views/chat/Chat.vue"
    "@/views/MessageDetail.vue" = "@/views/message/MessageDetail.vue"
    "@/views/403.vue" = "@/views/error/403.vue"
    "@/views/NotFound.vue" = "@/views/error/NotFound.vue"
    
    # API - Auth
    "@/api/auth" = "@/api/auth/auth"
    "from '@/api/auth'" = "from '@/api/auth/auth'"
    
    # API - Content
    "@/api/article" = "@/api/content/article"
    "from '@/api/article'" = "from '@/api/content/article'"
    "@/api/article-category" = "@/api/content/article-category"
    "from '@/api/article-category'" = "from '@/api/content/article-category'"
    "@/api/article-comment" = "@/api/content/article-comment"
    "from '@/api/article-comment'" = "from '@/api/content/article-comment'"
    "@/api/category" = "@/api/content/category"
    "from '@/api/category'" = "from '@/api/content/category'"
    "@/api/column" = "@/api/content/column"
    "from '@/api/column'" = "from '@/api/content/column'"
    "@/api/tag" = "@/api/content/tag"
    "from '@/api/tag'" = "from '@/api/content/tag'"
    
    # API - User
    "@/api/user" = "@/api/user/user"
    "from '@/api/user'" = "from '@/api/user/user'"
    "@/api/user-level" = "@/api/user/user-level"
    "from '@/api/user-level'" = "from '@/api/user/user-level'"
    "@/api/check-in" = "@/api/user/check-in"
    "from '@/api/check-in'" = "from '@/api/user/check-in'"
    "@/api/wallet" = "@/api/user/wallet"
    "from '@/api/wallet'" = "from '@/api/user/wallet'"
    
    # API - Chat
    "@/api/chat" = "@/api/chat/chat"
    "from '@/api/chat'" = "from '@/api/chat/chat'"
    "@/api/group" = "@/api/chat/group"
    "from '@/api/group'" = "from '@/api/chat/group'"
    
    # API - Social
    "@/api/friend" = "@/api/social/friend"
    "from '@/api/friend'" = "from '@/api/social/friend'"
    "@/api/comment" = "@/api/social/comment"
    "from '@/api/comment'" = "from '@/api/social/comment'"
    "@/api/message" = "@/api/social/message"
    "from '@/api/message'" = "from '@/api/social/message'"
    
    # API - System
    "@/api/file" = "@/api/system/file"
    "from '@/api/file'" = "from '@/api/system/file'"
    "@/api/notification" = "@/api/system/notification"
    "from '@/api/notification'" = "from '@/api/system/notification'"
    
    # Components - Blog to Content
    "@/components/blog/" = "@/views/content/components/"
    
    # Components - Chat
    "@/components/chat/" = "@/views/chat/components/"
    
    # Components - Profile to User
    "@/components/profile/" = "@/views/user/components/"
    
    # Components - Message
    "@/components/message/" = "@/views/message/components/"
    
    # Components - Comment to Business
    "@/components/comment/" = "@/components/business/"
    
    # Components - Sidebar to Business
    "@/components/sidebar/HotRankingSidebar" = "@/components/business/HotRankingSidebar"
    "@/components/sidebar/LatestCommentsSidebar" = "@/components/business/LatestCommentsSidebar"
}

# Get all TypeScript and Vue files
$files = Get-ChildItem -Path $srcPath -Include *.ts,*.vue,*.tsx -Recurse -File

$totalFiles = $files.Count
$updatedFiles = 0
$currentFile = 0

Write-Host "Found $totalFiles files to process" -ForegroundColor Cyan

foreach ($file in $files) {
    $currentFile++
    $relativePath = $file.FullName.Substring((Get-Location).Path.Length + 1)
    
    Write-Progress -Activity "Updating imports" -Status "Processing $relativePath" -PercentComplete (($currentFile / $totalFiles) * 100)
    
    $content = Get-Content $file.FullName -Raw -Encoding UTF8
    $originalContent = $content
    $fileUpdated = $false
    
    foreach ($oldPath in $pathMappings.Keys) {
        $newPath = $pathMappings[$oldPath]
        
        if ($content -match [regex]::Escape($oldPath)) {
            $content = $content -replace [regex]::Escape($oldPath), $newPath
            $fileUpdated = $true
        }
    }
    
    if ($fileUpdated) {
        Set-Content -Path $file.FullName -Value $content -Encoding UTF8 -NoNewline
        $updatedFiles++
        Write-Host "  Updated: $relativePath" -ForegroundColor Gray
    }
}

Write-Progress -Activity "Updating imports" -Completed

Write-Host "`nImport paths updated!" -ForegroundColor Green
Write-Host "Total files processed: $totalFiles" -ForegroundColor Cyan
Write-Host "Files updated: $updatedFiles" -ForegroundColor Cyan
