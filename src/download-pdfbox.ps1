Write-Host "Downloading correct PDFBox standalone JAR (20 MB)..." -ForegroundColor Cyan
$url = "https://archive.apache.org/dist/pdfbox/2.0.36/pdfbox-app-2.0.36.jar"
$output = "pdfbox-app-2.0.36.jar"
Invoke-WebRequest -Uri $url -OutFile $output
if ((Get-Item $output).Length -eq 20945408) {
    Write-Host "Download successful! File size is correct (20 MB)." -ForegroundColor Green
} else {
    Write-Host "Download failed or file size incorrect. Please try manual download from: $url" -ForegroundColor Red
}