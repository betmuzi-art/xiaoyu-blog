# Verify refactoring - Quick checks

Write-Host "Verifying refactoring..." -ForegroundColor Green

$errors = 0
$warnings = 0

# Check if new directories exist
Write-Host "`nChecking directory structure..." -ForegroundColor Yellow

$requiredDirs = @(
    "src/api/auth",
    "src/api/content",
    "src/api/user",
    "src/api/chat",
    "src/api/social",
    "src/api/system",
    "src/views/auth",
    "src/views/home",
    "src/views/content",
    "src/views/user",
    "src/views/chat",
    "src/views/message",
    "src/views/error",
    "src/components/business",
    "src/router/modules"
)

foreach ($dir in $requiredDirs) {
    if (-not (Test-Path $dir)) {
        Write-Host "  ERROR: Missing directory: $dir" -ForegroundColor Red
        $errors++
    } else {
        Write-Host "  OK: $dir" -ForegroundColor Gray
    }
}

# Check if key files exist
Write-Host "`nChecking key files..." -ForegroundColor Yellow

$requiredFiles = @(
    "src/api/index.ts",
    "src/router/modules/auth.ts",
    "src/router/modules/content.ts",
    "src/router/modules/user.ts",
    "src/router/modules/chat.ts",
    "src/router/modules/message.ts",
    "src/views/auth/Login.vue",
    "src/views/home/Home.vue",
    "src/views/content/Blog.vue",
    "src/views/user/Profile.vue",
    "src/views/chat/Chat.vue"
)

foreach ($file in $requiredFiles) {
    if (-not (Test-Path $file)) {
        Write-Host "  ERROR: Missing file: $file" -ForegroundColor Red
        $errors++
    } else {
        Write-Host "  OK: $file" -ForegroundColor Gray
    }
}

# Check for old import patterns
Write-Host "`nChecking for old import patterns..." -ForegroundColor Yellow

$filesToCheck = Get-ChildItem -Path "src" -Include *.ts,*.vue -Recurse -File | 
    Where-Object { $_.FullName -notmatch "node_modules" }

$oldPatterns = @(
    "@/views/Login\.vue",
    "@/views/Home\.vue",
    "@/views/Blog\.vue",
    "@/api/article[^-/]",
    "@/api/user[^-/]",
    "@/components/blog/",
    "@/components/chat/",
    "@/components/profile/"
)

$foundOldPatterns = 0

foreach ($file in $filesToCheck) {
    $content = Get-Content $file.FullName -Raw
    
    foreach ($pattern in $oldPatterns) {
        if ($content -match $pattern) {
            $relativePath = $file.FullName.Substring((Get-Location).Path.Length + 1)
            Write-Host "  WARNING: Old pattern '$pattern' found in: $relativePath" -ForegroundColor Yellow
            $warnings++
            $foundOldPatterns++
            break
        }
    }
}

if ($foundOldPatterns -eq 0) {
    Write-Host "  OK: No old import patterns found" -ForegroundColor Gray
}

# Summary
Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "Verification Summary" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

if ($errors -eq 0 -and $warnings -eq 0) {
    Write-Host "SUCCESS: All checks passed!" -ForegroundColor Green
    Write-Host "`nNext steps:" -ForegroundColor Yellow
    Write-Host "1. Run 'npm run dev' to start the dev server" -ForegroundColor White
    Write-Host "2. Test all major features" -ForegroundColor White
    Write-Host "3. Run '.\scripts\cleanup-old-files.ps1' to remove old files" -ForegroundColor White
} elseif ($errors -eq 0) {
    Write-Host "PASSED with warnings" -ForegroundColor Yellow
    Write-Host "Errors: $errors" -ForegroundColor White
    Write-Host "Warnings: $warnings" -ForegroundColor Yellow
    Write-Host "`nPlease review the warnings above." -ForegroundColor Yellow
} else {
    Write-Host "FAILED" -ForegroundColor Red
    Write-Host "Errors: $errors" -ForegroundColor Red
    Write-Host "Warnings: $warnings" -ForegroundColor Yellow
    Write-Host "`nPlease fix the errors above before proceeding." -ForegroundColor Red
}

Write-Host ""
