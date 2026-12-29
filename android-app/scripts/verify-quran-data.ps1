$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $PSScriptRoot
$assets = Join-Path $projectRoot 'app\src\main\assets'
$textPath = Join-Path $assets 'quran-uthmani.txt'
$metadataPath = Join-Path $assets 'quran-data.xml'

$expectedTextHash = '6933E133DD56DB778C801BF738848454E43648105A151E8D84D86A7CAE39EC5F'
$expectedMetadataHash = '8867C1D88191472ADEC9DB694B3CD9F135B1A2EF580574D32CF888DCB22C5C7A'

foreach ($path in @($textPath, $metadataPath)) {
    if (-not (Test-Path -LiteralPath $path -PathType Leaf)) {
        throw "Required Quran data file is missing: $path"
    }
}

$textHash = (Get-FileHash -LiteralPath $textPath -Algorithm SHA256).Hash
if ($textHash -ne $expectedTextHash) {
    throw "Tanzil Quran text hash mismatch: $textHash"
}

$metadataHash = (Get-FileHash -LiteralPath $metadataPath -Algorithm SHA256).Hash
if ($metadataHash -ne $expectedMetadataHash) {
    throw "Tanzil metadata hash mismatch: $metadataHash"
}

$verseCounts = @{}
$expectedSurah = 1
$expectedAyah = 1
$verseTotal = 0

foreach ($line in [System.IO.File]::ReadAllLines($textPath, [System.Text.Encoding]::UTF8)) {
    if ([string]::IsNullOrWhiteSpace($line) -or $line.StartsWith('#')) {
        continue
    }

    $parts = $line.Split('|', 3)
    if ($parts.Length -ne 3 -or [string]::IsNullOrWhiteSpace($parts[2])) {
        throw "Malformed Quran verse record: $line"
    }

    $surah = [int]$parts[0]
    $ayah = [int]$parts[1]
    if ($surah -gt $expectedSurah) {
        if ($surah -ne ($expectedSurah + 1) -or $ayah -ne 1) {
            throw "Unexpected surah transition at ${surah}:${ayah}"
        }
        $expectedSurah = $surah
        $expectedAyah = 1
    }

    if ($surah -ne $expectedSurah -or $ayah -ne $expectedAyah) {
        throw "Unexpected verse order at ${surah}:${ayah}; expected ${expectedSurah}:${expectedAyah}"
    }

    $verseCounts[$surah] = ($verseCounts[$surah] + 1)
    $verseTotal++
    $expectedAyah++
}

if ($verseTotal -ne 6236 -or $verseCounts.Count -ne 114 -or $expectedSurah -ne 114 -or $expectedAyah -ne 7) {
    throw "Unexpected Quran dimensions: $verseTotal verses across $($verseCounts.Count) surahs"
}

[xml]$metadata = [System.IO.File]::ReadAllText($metadataPath, [System.Text.Encoding]::UTF8)
$root = $metadata.DocumentElement
if ($root.GetAttribute('license') -ne 'cc-by') {
    throw "Unexpected Tanzil metadata license: $($root.GetAttribute('license'))"
}

$surahMetadata = $metadata.SelectNodes('/quran/suras/sura')
if ($surahMetadata.Count -ne 114) {
    throw "Expected 114 metadata surahs; found $($surahMetadata.Count)"
}

$offset = 0
foreach ($item in $surahMetadata) {
    $index = [int]$item.GetAttribute('index')
    $count = [int]$item.GetAttribute('ayas')
    $start = [int]$item.GetAttribute('start')
    if ($index -lt 1 -or $index -gt 114 -or $start -ne $offset -or $verseCounts[$index] -ne $count) {
        throw "Metadata mismatch for surah $index"
    }

    $offset += $count
}

if ($offset -ne 6236) {
    throw "Metadata verse total does not equal 6236: $offset"
}

$partitionCounts = @{
    juzs = 30
    hizbs = 240
    pages = 604
}
foreach ($partition in $partitionCounts.GetEnumerator()) {
    $count = $metadata.SelectNodes("/quran/$($partition.Key)/*").Count
    if ($count -ne $partition.Value) {
        throw "Unexpected $($partition.Key) metadata count: $count"
    }
}

Write-Output 'Quran data verified: 6,236 ordered verses, 114 matching surah counts, 30 juz, 240 quarter-hizb markers, and 604 pages.'
