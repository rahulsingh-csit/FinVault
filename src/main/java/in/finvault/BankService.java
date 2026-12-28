package in.finvault;

import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BankService {
    private final Customers customers;
    private final Accounts accounts;
    private final Ledger ledger;

    BankService(Customers customers, Accounts accounts, Ledger ledger) {
        this.customers = customers;
        this.accounts = accounts;
        this.ledger = ledger;
    }

    public Customer register(String name, String email) {
        return customers.save(new Customer(name.trim(), email.toLowerCase(Locale.ROOT)));
    }

    public Account open(long customerId) {
        Customer owner = customers.findById(customerId).orElseThrow();
        return accounts.save(new Account(owner));
    }

    public Account get(long id) {
        return accounts.findById(id).orElseThrow();
    }

    public List<LedgerEntry> history(long id) {
        get(id);
        return ledger.findByAccountIdOrderByIdDesc(id);
    }

    private Account lock(long id) {
        return accounts.findLockedById(id).orElseThrow();
    }

    private void post(Account account, UUID ref, String kind, BigDecimal delta) {
        account.change(delta);
        ledger.save(new LedgerEntry(account, ref, kind, delta));
    }

    private void validate(BigDecimal amount) {
        if (amount.signum() <= 0 || amount.scale() > 2)
            throw new IllegalArgumentException("Use a positive amount with at most two decimals");
    }

    public Account deposit(long id, BigDecimal amount) {
        validate(amount);
        Account account = lock(id);
        post(account, UUID.randomUUID(), "DEPOSIT", amount);
        return account;
    }

    public Account withdraw(long id, BigDecimal amount) {
        validate(amount);
        Account account = lock(id);
        post(account, UUID.randomUUID(), "WITHDRAWAL", amount.negate());
        return account;
    }

    public UUID transfer(long from, long to, BigDecimal amount) {
        validate(amount);
        if (from == to) throw new IllegalArgumentException("Choose two different accounts");
        // Acquire both locks in the same order even for opposite transfers.
        Account first = lock(Math.min(from, to));
        Account second = lock(Math.max(from, to));
        UUID ref = UUID.randomUUID();
        // Both entries commit together. An unchecked exception rolls back both.
        post(from < to ? first : second, ref, "TRANSFER_OUT", amount.negate());
        post(from < to ? second : first, ref, "TRANSFER_IN", amount);
        return ref;
    }
}
