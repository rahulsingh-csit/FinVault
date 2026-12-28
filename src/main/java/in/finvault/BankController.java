package in.finvault;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name="bearer")
@io.swagger.v3.oas.annotations.security.SecurityScheme(name="bearer", type=io.swagger.v3.oas.annotations.enums.SecuritySchemeType.HTTP, scheme="bearer", bearerFormat="JWT")
@RestController
@RequestMapping("/api")
public class BankController {
    private final BankService bank;
    private final Accounts accounts;
    BankController(BankService bank, Accounts accounts) { this.bank = bank; this.accounts = accounts; }

    private long owner() {
        return Long.parseLong(org.springframework.security.core.context.SecurityContextHolder
                .getContext().getAuthentication().getName());
    }

    private void verify(long id) {
        if (!accounts.existsByIdAndOwnerId(id, owner())) throw new NoSuchElementException();
    }

    public record Movement(@Positive long accountId,
                           @NotNull @Positive @Digits(integer=16, fraction=2) BigDecimal amount) {}
    public record Transfer(@Positive long fromAccountId, @Positive long toAccountId,
                           @NotNull @Positive @Digits(integer=16, fraction=2) BigDecimal amount) {}

    @GetMapping("/accounts")
    public List<Account> list() { return accounts.findByOwnerIdOrderById(owner()); }

    @PostMapping("/accounts")
    public Account open() { return bank.open(owner()); }

    @GetMapping("/accounts/{id}")
    public Account details(@PathVariable long id) { verify(id); return bank.get(id); }

    @GetMapping("/accounts/{id}/balance")
    public Map<String, BigDecimal> balance(@PathVariable long id) {
        verify(id);
        return Map.of("balance", bank.get(id).getBalance());
    }

    @PostMapping("/accounts/deposit")
    public Account deposit(@Valid @RequestBody Movement input) {
        verify(input.accountId());
        return bank.deposit(input.accountId(), input.amount());
    }

    @PostMapping("/accounts/withdraw")
    public Account withdraw(@Valid @RequestBody Movement input) {
        verify(input.accountId());
        return bank.withdraw(input.accountId(), input.amount());
    }

    @PostMapping("/accounts/transfer")
    public Map<String, UUID> transfer(@Valid @RequestBody Transfer input) {
        verify(input.fromAccountId());
        return Map.of("referenceId", bank.transfer(input.fromAccountId(), input.toAccountId(), input.amount()));
    }

    @GetMapping("/accounts/{id}/transactions")
    public List<LedgerEntry> history(@PathVariable long id) { verify(id);
        return bank.history(id); }
}
