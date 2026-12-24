# 一键启动 AI 职业规划系统（后端 + Node AI + 前端 + 基础设施）
$ErrorActionPreference = 'Continue'
$root = $PSScriptRoot

Write-Host "===== 启动基础设施 =====" -ForegroundColor Cyan

if (Get-Service neo4j -ErrorAction SilentlyContinue) {
    if ((Get-Service neo4j).Status -ne 'Running') { Start-Service neo4j; Write-Host "[OK] Neo4j 已启动" }
    else { Write-Host "[OK] Neo4j 已在运行" }
} else { Write-Host "[提示] 未检测到 Neo4j 服务，图谱功能不可用" -ForegroundColor Yellow }

if (Get-Service MySQL80 -ErrorAction SilentlyContinue) {
    if ((Get-Service MySQL80).Status -ne 'Running') { Start-Service MySQL80; Write-Host "[OK] MySQL 已启动" }
    else { Write-Host "[OK] MySQL 已在运行" }
} else { Write-Host "[提示] 未检测到 MySQL80 服务" -ForegroundColor Yellow }

docker start qdrant 2>$null | Out-Null
if ($LASTEXITCODE -eq 0) { Write-Host "[OK] Qdrant 向量库已启动" }
else { Write-Host "[提示] Qdrant 未运行，可用: docker run -d -p 6333:6333 qdrant/qdrant" -ForegroundColor Yellow }

Write-Host "`n===== 启动应用 =====" -ForegroundColor Cyan

# Node AI 服务 (3000)
Start-Process cmd -ArgumentList '/c','node server.js' -WorkingDirectory $root -WindowStyle Minimized
Write-Host "[启动中] Node AI 服务 (3000)"

# Spring Boot 后端 (8080)，使用本地密钥配置 application-local.properties
Start-Process cmd -ArgumentList '/c','mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=local' -WorkingDirectory "$root\coursedesign" -WindowStyle Minimized
Write-Host "[启动中] 后端 (8080)"

# 前端 (5173)
Start-Process cmd -ArgumentList '/c','npm run dev' -WorkingDirectory "$root\coursedesignfront" -WindowStyle Minimized
Write-Host "[启动中] 前端 (5173)"

Write-Host "`n全部命令已下发，请等待 1-2 分钟。" -ForegroundColor Green
Write-Host "前端首页:       http://localhost:5173"
Write-Host "智能职业搜索:   http://localhost:5173/#/hybrid-search"
