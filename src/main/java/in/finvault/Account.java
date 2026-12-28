package in.finvault;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
public class Account {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Customer owner;
    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal balance = new BigDecimal("0.00");

    protected Account() {}
    Account(Customer owner) { this.owner = owner; }
    public Long getId() { return id; }
    public Long getCustomerId() { return owner.id; }
    public BigDecimal getBalance() { return balance; }

    void change(BigDecimal delta) {
        BigDecimal next = balance.add(delta);
        if (next.signum() < 0) throw new IllegalArgumentException("Insufficient balance");
        if (next.compareTo(new BigDecimal("9999999999999999.99")) > 0)
            throw new IllegalArgumentException("Balance limit exceeded");
        balance = next;
    }
}
