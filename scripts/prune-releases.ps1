param(
    [int]$Keep = 5
)

$ErrorActionPreference = "Stop"

$repoRoot = Split-Path -Parent $PSScriptRoot
Push-Location $repoRoot
try {
    $releases = gh release list --limit 200 --json tagName,createdAt |
        ConvertFrom-Json |
        Sort-Object createdAt -Descending

    $keepTags = @()
    if ($releases.Count -gt 0) {
        $keepTags = @($releases | Select-Object -First $Keep | ForEach-Object { $_.tagName })
    }

    $toDelete = @($releases | Select-Object -Skip $Keep)
    foreach ($rel in $toDelete) {
        Write-Output "Deleting old release: $($rel.tagName)"
        gh release delete $rel.tagName --yes --cleanup-tag
        if ($LASTEXITCODE -ne 0) {
            throw "Failed to delete release $($rel.tagName)"
        }
    }

    # Prune any orphan remote/local tags outside the kept release set
    $remoteTagLines = git ls-remote --tags origin
    foreach ($line in $remoteTagLines) {
        if ($line -match "refs/tags/([^\^]+)$") {
            $tag = $Matches[1]
            if ($tag -notin $keepTags) {
                Write-Output "Deleting orphan remote tag: $tag"
                git push origin ":refs/tags/$tag"
            }
        }
    }

    git fetch --prune --prune-tags origin | Out-Null
    $localTags = git tag -l
    foreach ($tag in $localTags) {
        if ($tag -and ($tag -notin $keepTags)) {
            Write-Output "Deleting orphan local tag: $tag"
            git tag -d $tag | Out-Null
        }
    }

    Write-Output "Retained releases ($($keepTags.Count)/$Keep): $($keepTags -join ', ')"
}
finally {
    Pop-Location
}
