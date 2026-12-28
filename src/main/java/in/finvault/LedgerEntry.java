package in.finvault;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
public class LedgerEntry {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @JsonIgnore @ManyToOne(optional = false)
    private Account account;
    public UUID referenceId;
    public String kind;
    @Column(precision = 18, scale = 2, nullable = false)
    public BigDecimal delta;
    public Instant createdAt;

    protected LedgerEntry() {}
    LedgerEntry(Account account, UUID referenceId, String kind, BigDecimal delta) {
        this.account = account;
        this.referenceId = referenceId;
        this.kind = kind;
        this.delta = delta;
        this.createdAt = Instant.now();
    }
}
