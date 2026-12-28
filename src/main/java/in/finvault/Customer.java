package in.finvault;

import jakarta.persistence.*;

@Entity
public class Customer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @Column(nullable = false)
    public String name;
    @Column(nullable = false, unique = true)
    public String email;

    @com.fasterxml.jackson.annotation.JsonIgnore
    private String passwordHash;
    void setHash(String hash) { passwordHash = hash; }
    String hash() { return passwordHash; }
    protected Customer() {}
    Customer(String name, String email) {
        this.name = name;
        this.email = email;
    }
}
