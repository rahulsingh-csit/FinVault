$ErrorActionPreference = 'Stop'
$baseUrl = 'http://127.0.0.1:8080/api'
function Invoke-FinVaultPost($path, $data) {
    Invoke-RestMethod -Uri "$baseUrl/$path" -Method Post -ContentType 'application/json' -Body ($data | ConvertTo-Json)
}
$tag = [guid]::NewGuid().ToString()
$alice = Invoke-FinVaultPost 'customers' @{name='Alice'; email="alice-$tag@example.com"}
$bob = Invoke-FinVaultPost 'customers' @{name='Bob'; email="bob-$tag@example.com"}
$sender = Invoke-FinVaultPost 'accounts' @{customerId=$alice.id}
$receiver = Invoke-FinVaultPost 'accounts' @{customerId=$bob.id}
Invoke-FinVaultPost 'accounts/deposit' @{accountId=$sender.id; amount=1000} | Out-Null
$receipt = Invoke-FinVaultPost 'accounts/transfer' @{fromAccountId=$sender.id; toAccountId=$receiver.id; amount=250}
$left = Invoke-RestMethod "$baseUrl/accounts/$($sender.id)/balance"
$right = Invoke-RestMethod "$baseUrl/accounts/$($receiver.id)/balance"
if ($left.balance -ne 750 -or $right.balance -ne 250) { throw 'Unexpected balances' }
Write-Host "Transfer $($receipt.referenceId)"
Write-Host "Alice (account $($sender.id)) INR $($left.balance)"
Write-Host "Bob (account $($receiver.id)) INR $($right.balance)"
Invoke-RestMethod "$baseUrl/accounts/$($sender.id)/transactions" | ConvertTo-Json
