package in.finvault;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class BankController {
    private final BankService bank;
    BankController(BankService bank) { this.bank = bank; }

    public record Registration(@NotBlank @Size(max=100) String name,
                               @NotBlank @Email @Size(max=200) String email) {}
    public record Opening(@Positive long customerId) {}
    public record Movement(@Positive long accountId,
                           @NotNull @Positive @Digits(integer=16, fraction=2) BigDecimal amount) {}
    public record Transfer(@Positive long fromAccountId, @Positive long toAccountId,
                           @NotNull @Positive @Digits(integer=16, fraction=2) BigDecimal amount) {}

    @PostMapping("/customers")
    public Customer register(@Valid @RequestBody Registration input) {
        return bank.register(input.name(), input.email());
    }

    @PostMapping("/accounts")
    public Account open(@Valid @RequestBody Opening input) {
        return bank.open(input.customerId());
    }

    @GetMapping("/accounts/{id}")
    public Account details(@PathVariable long id) { return bank.get(id); }

    @GetMapping("/accounts/{id}/balance")
    public Map<String, BigDecimal> balance(@PathVariable long id) {
        return Map.of("balance", bank.get(id).getBalance());
    }

    @PostMapping("/accounts/deposit")
    public Account deposit(@Valid @RequestBody Movement input) {
        return bank.deposit(input.accountId(), input.amount());
    }

    @PostMapping("/accounts/withdraw")
    public Account withdraw(@Valid @RequestBody Movement input) {
        return bank.withdraw(input.accountId(), input.amount());
    }

    @PostMapping("/accounts/transfer")
    public Map<String, UUID> transfer(@Valid @RequestBody Transfer input) {
        return Map.of("referenceId", bank.transfer(input.fromAccountId(), input.toAccountId(), input.amount()));
    }

    @GetMapping("/accounts/{id}/transactions")
    public List<LedgerEntry> history(@PathVariable long id) { return bank.history(id); }
}
