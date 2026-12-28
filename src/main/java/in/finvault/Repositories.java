package in.finvault;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;

interface Customers extends JpaRepository<Customer, Long> { Optional<Customer> findByEmail(String email); }
interface Accounts extends JpaRepository<Account, Long> {
    List<Account> findByOwnerIdOrderById(Long id);
    boolean existsByIdAndOwnerId(Long id, Long ownerId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Account> findLockedById(Long id);
}
interface Ledger extends JpaRepository<LedgerEntry, Long> {
    List<LedgerEntry> findByAccountIdOrderByIdDesc(Long accountId);
}
