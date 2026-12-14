param()

$ErrorActionPreference = 'Stop'
$ServerDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$JavaHome = 'C:\Program Files\OpenJDK25U-jdk_x64_windows_hotspot_25_36\jdk-25+36'
$env:JAVA_HOME = $JavaHome
$BaseUrl = 'http://127.0.0.1:8080/api/ranks'
$LogFile = Join-Path $ServerDir 'server-console.log'
$ErrorLogFile = Join-Path $ServerDir 'server-console.err.log'

$script:StartedByScript = $false
$script:ServerJob = $null

# 通过 HTTP 健康检查判断服务端是否已就绪。
# 使用 cloud 的 GET 接口，因为它比 PvP 端口更容易返回明确状态码。
function Test-Server {
    try {
        $response = Invoke-WebRequest -Uri "$BaseUrl`?limit=1" -UseBasicParsing -TimeoutSec 2
        return $response.StatusCode -eq 200
    } catch {
        return $false
    }
}

# 如果服务端未运行，则用后台 Job 启动 Gradle。
# 使用 Start-Job 而不是 Start-Process，避免 Windows PowerShell
# 在复制环境变量（no_proxy/NO_PROXY）时抛出重复键异常。
function Start-Server {
    if (Test-Server) {
        Write-Host '服务端已经在运行。' -ForegroundColor Green
        return
    }

    Write-Host '正在启动服务端...' -ForegroundColor Yellow
    Remove-Item $LogFile -Force -ErrorAction SilentlyContinue
    Remove-Item $ErrorLogFile -Force -ErrorAction SilentlyContinue

    $env:JAVA_HOME = $JavaHome
    $script:ServerJob = Start-Job -ScriptBlock {
        param($dir, $java, $log, $err)
        $env:JAVA_HOME = $java
        Set-Location $dir
        & .\gradlew.bat run --console=plain *> $log
    } -ArgumentList $ServerDir, $JavaHome, $LogFile, $ErrorLogFile

    for ($i = 0; $i -lt 120; $i++) {
        Start-Sleep -Milliseconds 500
        if (Test-Server) {
            $script:StartedByScript = $true
            Write-Host '服务端启动成功：' -ForegroundColor Green
            Write-Host '  PvP        : 8888'
            Write-Host '  云排行榜   : 8080'
            return
        }
    }

    Write-Host '服务端启动超时，请查看日志。' -ForegroundColor Red
    Get-Content $LogFile -Tail 30 -ErrorAction SilentlyContinue
    throw 'server start timeout'
}

# 停止服务端：优先按 8888/8080 的监听进程结束 Java，
# 再清理启动 Job，避免只停 Gradle 而留下 Java 子进程。
function Stop-Server {
    $stopped = $false
    foreach ($port in @(8888, 8080)) {
        $listeners = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
        foreach ($listener in $listeners) {
            Stop-Process -Id $listener.OwningProcess -Force -ErrorAction SilentlyContinue
            $stopped = $true
        }
    }

    if ($script:ServerJob) {
        Stop-Job -Job $script:ServerJob -ErrorAction SilentlyContinue
        Remove-Job -Job $script:ServerJob -Force -ErrorAction SilentlyContinue
    }

    $script:ServerJob = $null
    $script:StartedByScript = $false

    if ($stopped) {
        Write-Host '服务端已停止。' -ForegroundColor Green
    } else {
        Write-Host '没有发现正在运行的服务端。' -ForegroundColor Yellow
    }
}

# 将用户输入的 easy/normal/hard/中文 转成协议中的难度值。
# INVALID 表示输入了无法识别的难度。
function Normalize-Difficulty([string]$value) {
    if ([string]::IsNullOrWhiteSpace($value)) {
        return $null
    }
    switch ($value.Trim().ToLowerInvariant()) {
        'easy'   { return 'EASY' }
        '简单'   { return 'EASY' }
        'normal' { return 'NORMAL' }
        '中等'   { return 'NORMAL' }
        'hard'   { return 'HARD' }
        '困难'   { return 'HARD' }
        'all'    { return $null }
        '全部'   { return $null }
        default  { return 'INVALID' }
    }
}

# 查询并格式化榜单，id 是删除操作需要的数据库主键。
function Show-Ranks([string]$difficulty) {
    $uri = "$BaseUrl`?limit=100"
    if ($difficulty) {
        $uri += "&difficulty=$difficulty"
    }

    $response = Invoke-RestMethod -Uri $uri -Method Get -TimeoutSec 10
    $ranks = @()
    if ($null -ne $response) {
        $ranks = @($response)
    }
    if ($ranks.Count -eq 0) {
        Write-Host '（暂无记录）' -ForegroundColor Yellow
        return
    }

    $ranks |
        Select-Object id, name, score, difficulty, time |
        Format-Table -AutoSize |
        Out-String |
        Write-Host
}

# 清空全部或指定难度；操作不可撤销，因此先要求输入 y 确认。
function Clear-Ranks([string]$difficulty) {
    $scope = if ($difficulty) { $difficulty } else { '全部难度' }
    $answer = Read-Host "确认清空 $scope 的云排行榜记录？输入 y 确认"
    if ($answer -ne 'y' -and $answer -ne 'Y') {
        Write-Host '已取消。' -ForegroundColor Yellow
        return
    }

    $uri = $BaseUrl
    if ($difficulty) {
        $uri += "?difficulty=$difficulty"
    }
    $result = Invoke-RestMethod -Uri $uri -Method Delete -TimeoutSec 10
    Write-Host "已删除 $($result.deleted) 条记录。" -ForegroundColor Green
}

# 按数据库主键删除单条记录；先校验 id 是正整数。
function Delete-Rank([string]$idText) {
    $id = 0L
    if (-not [long]::TryParse($idText, [ref]$id) -or $id -le 0) {
        Write-Host '用法：delete <记录ID>' -ForegroundColor Yellow
        return
    }

    $result = Invoke-RestMethod -Uri "$BaseUrl/$id" -Method Delete -TimeoutSec 10
    if ($result.deleted -gt 0) {
        Write-Host "已删除记录 $id。" -ForegroundColor Green
    } else {
        Write-Host "没有找到记录 $id。" -ForegroundColor Yellow
    }
}

function Show-Help {
    Write-Host ''
    Write-Host '可用命令：' -ForegroundColor Cyan
    Write-Host '  list [easy|normal|hard]   查看云排行榜'
    Write-Host '  delete <id>               删除指定 ID 的记录'
    Write-Host '  clear [easy|normal|hard]  清空全部或指定难度'
    Write-Host '  status                    查看服务端状态'
    Write-Host '  logs                      查看服务端最近日志'
    Write-Host '  start                     启动服务端（如果未运行）'
    Write-Host '  stop                      停止服务端'
    Write-Host '  detach                    退出管理界面但保留服务端'
    Write-Host '  help                      显示帮助'
    Write-Host '  quit                      停止服务端并退出'
    Write-Host ''
}

Clear-Host
Write-Host '========================================' -ForegroundColor Cyan
Write-Host '      AircraftWar 服务端管理控制台' -ForegroundColor Cyan
Write-Host '========================================' -ForegroundColor Cyan
Write-Host ''

try {
    Start-Server
    Show-Help

    while ($true) {
        $line = Read-Host 'server'
        if ([string]::IsNullOrWhiteSpace($line)) {
            continue
        }

        $parts = $line.Trim() -split '\s+'
        $command = $parts[0].ToLowerInvariant()
        $argument = if ($parts.Length -gt 1) { $parts[1] } else { $null }
        $difficulty = Normalize-Difficulty $argument

        switch ($command) {
            'list' {
                if ($difficulty -eq 'INVALID') {
                    Write-Host '难度只能是 easy/normal/hard。' -ForegroundColor Yellow
                } else {
                    Show-Ranks $difficulty
                }
            }
            'delete' {
                Delete-Rank $argument
            }
            'clear' {
                if ($difficulty -eq 'INVALID') {
                    Write-Host '难度只能是 easy/normal/hard。' -ForegroundColor Yellow
                } else {
                    Clear-Ranks $difficulty
                }
            }
            'status' {
                if (Test-Server) {
                    Write-Host '服务端运行中：8888 / 8080' -ForegroundColor Green
                } else {
                    Write-Host '服务端未运行。' -ForegroundColor Red
                }
            }
            'logs' {
                Get-Content $LogFile -Tail 40 -ErrorAction SilentlyContinue
                Get-Content $ErrorLogFile -Tail 20 -ErrorAction SilentlyContinue
            }
            'start' {
                Start-Server
            }
            'stop' {
                Stop-Server
            }
            'detach' {
                $script:StartedByScript = $false
                Write-Host '已退出管理界面，服务端继续运行。' -ForegroundColor Green
                exit 0
            }
            'help' {
                Show-Help
            }
            'quit' {
                if ($script:StartedByScript) {
                    Stop-Server
                }
                exit 0
            }
            default {
                Write-Host "未知命令：$command，输入 help 查看帮助。" -ForegroundColor Yellow
            }
        }
    }
} finally {
    if ($script:StartedByScript) {
        Stop-Server
    }
}
