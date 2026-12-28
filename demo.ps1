$ErrorActionPreference = 'Stop'
$baseUrl = 'http://127.0.0.1:8080/api'
$tag = [guid]::NewGuid().ToString()
$login = @{name='Alice'; email="alice-$tag@example.com"; password=[guid]::NewGuid().ToString()}
$user = Invoke-RestMethod -Uri "$baseUrl/customers" -Method Post -ContentType 'application/json' -Body ($login | ConvertTo-Json)
$headers = @{ Authorization = "Bearer $($user.token)" }
function Invoke-FinVaultPost($path, $data) {
    Invoke-RestMethod -Uri "$baseUrl/$path" -Headers $headers -Method Post -ContentType 'application/json' -Body ($data | ConvertTo-Json)
}
$sender = @(Invoke-RestMethod -Uri "$baseUrl/accounts" -Headers $headers)[0]
$receiver = Invoke-FinVaultPost 'accounts' @{}
Invoke-FinVaultPost 'accounts/deposit' @{accountId=$sender.id; amount=1000} | Out-Null
$receipt = Invoke-FinVaultPost 'accounts/transfer' @{fromAccountId=$sender.id; toAccountId=$receiver.id; amount=250}
$left = Invoke-RestMethod "$baseUrl/accounts/$($sender.id)/balance" -Headers $headers
$right = Invoke-RestMethod "$baseUrl/accounts/$($receiver.id)/balance" -Headers $headers
if ($left.balance -ne 750 -or $right.balance -ne 250) { throw 'Unexpected balances' }
Write-Host "Transfer $($receipt.referenceId) completed. Balances $($left.balance) and $($right.balance)"
