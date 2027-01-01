param(
    [string]$MarkdownPath = "D:\Dev\balance-manager\docs\reports\balance-client-operation-api-contract.md",
    [string]$HtmlPath = "D:\temp-balance-client-operation-api-contract.html",
    [string]$PdfPath = "D:\Dev\balance-manager\docs\reports\balance-client-operation-api-contract.pdf"
)

if (-not (Test-Path -LiteralPath $MarkdownPath)) {
    throw "Markdown report not found: $MarkdownPath"
}

function Convert-InlineMarkdown([string]$Text) {
    $text = [Security.SecurityElement]::Escape($Text)
    $text = [regex]::Replace($text, '`([^`]+)`', '<code>$1</code>')
    $text = [regex]::Replace($text, '\*\*([^*]+)\*\*', '<strong>$1</strong>')
    $text = [regex]::Replace($text, '\[([^\]]+)\]\(([^)]+)\)', '<a href="$2">$1</a>')
    return $text
}

$md = [IO.File]::ReadAllText($MarkdownPath, [Text.UTF8Encoding]::new($false))
$reportDir = Split-Path -Parent $MarkdownPath
$inCode = $false
$inExecutionData = $false
$html = @"
<!doctype html>
<html lang="pt-BR">
<head>
<meta charset="utf-8">
<style>
  @page { size: A4; margin: 12mm; }
  body { font-family: Arial, sans-serif; font-size: 11pt; line-height: 1.35; color: #111; }
  h1 { font-size: 22pt; } h2 { font-size: 16pt; margin-top: 18pt; } h3 { font-size: 13pt; break-after: avoid; }
  pre { background:#f5f5f5; border:1px solid #ddd; padding:8px; white-space:pre-wrap; font-size:9pt; break-inside:avoid; }
  code { font-family:Consolas, monospace; }
  p { margin:6px 0; } li { margin:3px 0; }
  img { max-width:100%; height:auto; display:block; margin:8px auto 14px; break-inside:avoid; }
  .pass { color:#006400; font-weight:bold; font-size:12pt; margin:10px 0; }
  .fail { color:#8B0000; font-weight:bold; font-size:12pt; margin:10px 0; }
</style>
</head>
<body>
"@

foreach ($line in ($md -split "`r?`n")) {
    if ($line.StartsWith('```')) {
        if ($inCode) { $html += '</code></pre>'; $inCode = $false }
        else { $html += '<pre><code>'; $inCode = $true }
        continue
    }

    if ($inCode) {
        $html += [Security.SecurityElement]::Escape($line) + "`n"
        continue
    }

    if ($line -eq '## Dados da execução') {
        $inExecutionData = $true
        $html += '<h2>' + [Security.SecurityElement]::Escape($line.Substring(3)) + '</h2>'
        continue
    }

    if ($line.StartsWith('## ')) {
        $inExecutionData = $false
        $html += '<h2>' + [Security.SecurityElement]::Escape($line.Substring(3)) + '</h2>'
        continue
    }

    if ($line -match '^### (.+)$') {
        $html += '<h3>' + [Security.SecurityElement]::Escape($Matches[1]) + '</h3>'
        continue
    }

    if ($line.Contains('Resultado: PASSOU')) {
        $html += '<div class="pass">Resultado: PASSOU</div>'
        continue
    }
    if ($line.Contains('Resultado: FALHOU')) {
        $html += '<div class="fail">Resultado: FALHOU</div>'
        continue
    }

    if ($line -match '^- <strong><span style="color:#006400">PASSOU:\s*(\d+)</span></strong>$') {
        $html += '<div class="pass">PASSOU: ' + $Matches[1] + '</div>'
        continue
    }
    if ($line -match '^- <strong><span style="color:#8B0000">FALHOU:\s*(\d+)</span></strong>$') {
        $html += '<div class="fail">FALHOU: ' + $Matches[1] + '</div>'
        continue
    }

    if ($line.StartsWith('- ')) {
        $item = $line.Substring(2)

        if ($item.StartsWith('Início da execução:')) {
            $value = $item.Substring('Início da execução:'.Length).Trim()
            $html += '<li><strong>Início da execução: </strong>' + (Convert-InlineMarkdown $value) + '</li>'
            continue
        }
        if ($item.StartsWith('Fim da execução:')) {
            $value = $item.Substring('Fim da execução:'.Length).Trim()
            $html += '<li><strong>Fim da execução: </strong>' + (Convert-InlineMarkdown $value) + '</li>'
            continue
        }

        if ($item -match '^([^:]+):\s*(.*)$') {
            $executionLabels = @('Arquivo de origem','Mapeamento','Base efetiva da API','URL da interface Swagger','Navegador','Início da execução','Fim da execução','Origem da expectativa')
            $labelText = $Matches[1].Trim()
            if ($executionLabels -contains $labelText) {
                $label = [Security.SecurityElement]::Escape($labelText)
                $value = Convert-InlineMarkdown $Matches[2]
                $html += '<li><strong>' + $label + ': </strong>' + $value + '</li>'
            } else {
                $html += '<li>' + (Convert-InlineMarkdown $item) + '</li>'
            }
        } else {
            $html += '<li>' + (Convert-InlineMarkdown $item) + '</li>'
        }
        continue
    }

    if ([string]::IsNullOrWhiteSpace($line)) {
        $html += '<br>'
        continue
    }

    if ($line -match '!\[([^\]]*)\]\(([^)]+)\)') {
        $imageRelative = $Matches[2].Replace('/', '\')
        $imagePath = [IO.Path]::GetFullPath((Join-Path $reportDir $imageRelative))
        if (Test-Path -LiteralPath $imagePath) {
            $bytes = [IO.File]::ReadAllBytes($imagePath)
            $base64 = [Convert]::ToBase64String($bytes)
            $alt = [Security.SecurityElement]::Escape($Matches[1])
            $html += '<img alt="' + $alt + '" src="data:image/png;base64,' + $base64 + '" />'
        } else {
            $html += '<p><strong>Erro:</strong> evidência não encontrada: ' + [Security.SecurityElement]::Escape($imagePath) + '</p>'
        }
        continue
    }

    if ($line -match '^# (.+)$') {
        $inExecutionData = $false
        $html += '<h1>' + [Security.SecurityElement]::Escape($Matches[1]) + '</h1>'
        continue
    }

    $html += '<p>' + (Convert-InlineMarkdown $line) + '</p>'
}

$html += '</body></html>'
$html = $html.Replace('<li>Início da execução:', '<li><strong>Início da execução:</strong>')
$html = $html.Replace('<li>Fim da execução:', '<li><strong>Fim da execução:</strong>')
$html = [regex]::Replace($html, '<li>Início da execução:\s*(.*?)</li>', '<li><strong>Início da execução:</strong> $1</li>')
$html = [regex]::Replace($html, '<li>Fim da execução:\s*(.*?)</li>', '<li><strong>Fim da execução:</strong> $1</li>')
[IO.File]::WriteAllText($HtmlPath, $html, [Text.UTF8Encoding]::new($false))

Write-Output $HtmlPath