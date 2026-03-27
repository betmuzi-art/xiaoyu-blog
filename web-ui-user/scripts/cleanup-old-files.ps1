# Cleanup old files after refactoring
# WARNING: This script will DELETE files. Make sure everything works before running!

Write-Host "WARNING: This script will delete old files!" -ForegroundColor Red
Write-Host "Make sure you have tested all functionality before proceeding." -ForegroundColor Yellow
Write-Host ""
$confirm = Read-Host "Type 'YES' to continue"

if ($confirm -ne "YES") {
    Write-Host "Cleanup cancelled." -ForegroundColor Yellow
    exit
}

Write-Host "`nStarting cleanup..." -ForegroundColor Green

$srcPath = "src"
$deletedCount = 0

# Delete old view files
Write-Host "`nDeleting old view files..." -ForegroundColor Yellow

$oldViews = @(
    "$srcPath/views/Login.vue",
    "$srcPath/views/Home.vue",
    "$srcPath/views/About.vue",
    "$srcPath/views/Blog.vue",
    "$srcPath/views/ArticleDetail.vue",
    "$srcPath/views/ColumnDetail.vue",
    "$srcPath/views/Profile.vue",
    "$srcPath/views/UserProfile.vue",
    "$srcPath/views/MyPosts.vue",
    "$srcPath/views/MyLikes.vue",
    "$srcPath/views/Chat.vue",
    "$srcPath/views/MessageDetail.vue",
    "$srcPath/views/403.vue",
    "$srcPath/views/NotFound.vue"
)

foreach ($file in $oldViews) {
    if (Test-Path $file) {
        Remove-Item $file -Force
        Write-Host "  Deleted: $file" -ForegroundColor Gray
        $deletedCount++
    }
}

# Delete old component directories
Write-Host "`nDeleting old component directories..." -ForegroundColor Yellow

$oldComponentDirs = @(
    "$srcPath/components/blog",
    "$srcPath/components/chat",
    "$srcPath/components/profile",
    "$srcPath/components/message",
    "$srcPath/components/comment",
    "$srcPath/components/sidebar"
)

foreach ($dir in $oldComponentDirs) {
    if (Test-Path $dir) {
        $fileCount = (Get-ChildItem $dir -Recurse -File).Count
        Remove-Item $dir -Recurse -Force
        Write-Host "  Deleted: $dir ($fileCount files)" -ForegroundColor Gray
        $deletedCount += $fileCount
    }
}

# Delete old API files
Write-Host "`nDeleting old API files..." -ForegroundColor Yellow

$oldApiFiles = @(
    "$srcPath/api/auth.ts",
    "$srcPath/api/article.ts",
    "$srcPath/api/article-category.ts",
    "$srcPath/api/article-comment.ts",
    "$srcPath/api/category.ts",
    "$srcPath/api/column.ts",
    "$srcPath/api/tag.ts",
    "$srcPath/api/user.ts",
    "$srcPath/api/user-level.ts",
    "$srcPath/api/check-in.ts",
    "$srcPath/api/wallet.ts",
    "$srcPath/api/chat.ts",
    "$srcPath/api/group.ts",
    "$srcPath/api/friend.ts",
    "$srcPath/api/comment.ts",
    "$srcPath/api/message.ts",
    "$srcPath/api/file.ts",
    "$srcPath/api/notification.ts"
)

foreach ($file in $oldApiFiles) {
    if (Test-Path $file) {
        Remove-Item $file -Force
        Write-Host "  Deleted: $file" -ForegroundColor Gray
        $deletedCount++
    }
}

# Delete empty blog directory if exists
if (Test-Path "$srcPath/views/blog") {
    $blogFiles = Get-ChildItem "$srcPath/views/blog" -File
    if ($blogFiles.Count -eq 0) {
        Remove-Item "$srcPath/views/blog" -Force
        Write-Host "  Deleted: $srcPath/views/blog (empty directory)" -ForegroundColor Gray
    }
}

Write-Host "`nCleanup completed!" -ForegroundColor Green
Write-Host "Total items deleted: $deletedCount" -ForegroundColor Cyan
Write-Host ""
Write-Host "Next steps:" -ForegroundColor Yellow
Write-Host "1. Run 'npm run dev' to verify everything works" -ForegroundColor White
Write-Host "2. Test all major features" -ForegroundColor White
Write-Host "3. Commit the changes" -ForegroundColor White
