package in.finvault;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.profiles.active=test")
@AutoConfigureMockMvc
class BankTest {
    @Autowired BankService bank;
    @Autowired MockMvc mvc;
    long a, b;

    @BeforeEach void setup() {
        long customer = bank.register("Test", UUID.randomUUID() + "@example.com").id;
        a = bank.open(customer).getId();
        b = bank.open(customer).getId();
        bank.deposit(a, new BigDecimal("1000.00"));
    }

    @Test void transferLinksEntries() {
        var ref = bank.transfer(a, b, new BigDecimal("250.00"));
        assertEquals(new BigDecimal("750.00"), bank.get(a).getBalance());
        assertEquals(new BigDecimal("250.00"), bank.get(b).getBalance());
        assertEquals(ref, bank.history(a).get(0).referenceId);
        assertEquals(ref, bank.history(b).get(0).referenceId);
    }

    @Test void failedCreditRollsBackDebitAndLedger() {
        bank.deposit(b, new BigDecimal("9999999999999999.99"));
        assertThrows(IllegalArgumentException.class, () -> bank.transfer(a, b, BigDecimal.ONE));
        assertEquals(new BigDecimal("1000.00"), bank.get(a).getBalance());
        assertEquals(1, bank.history(a).size());
    }

    @Test void rejectBadMovements() {
        assertThrows(IllegalArgumentException.class, () -> bank.withdraw(a, new BigDecimal("1001")));
        assertThrows(IllegalArgumentException.class, () -> bank.transfer(a, a, BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class, () -> bank.deposit(a, BigDecimal.ZERO));
    }

    @Test void authenticationAndAccountIsolation() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
        mvc.perform(get("/api/accounts")).andExpect(status().isUnauthorized());
        String body = """
            {"name":"Sample","email":"sample@example.org","password":"Sample-password!"}
            """;
        mvc.perform(post("/api/customers").contentType("application/json").content(body))
            .andExpect(status().isOk()).andExpect(jsonPath("$.token").exists());
        mvc.perform(post("/api/auth/login").contentType("application/json")
            .content(body.replace("Sample-password!", "wrong"))).andExpect(status().isUnauthorized());
        var response = mvc.perform(post("/api/auth/login").contentType("application/json").content(body))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var json = new tools.jackson.databind.ObjectMapper();
        var bearer = "Bearer " + json.readTree(response).get("token").asString();
        var list = mvc.perform(get("/api/accounts").header("Authorization",bearer))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long mine = json.readTree(list).get(0).get("id").asLong();
        mvc.perform(get("/api/accounts/"+a+"/transactions").header("Authorization",bearer))
            .andExpect(status().isNotFound());
        mvc.perform(post("/api/accounts/transfer").header("Authorization",bearer).contentType("application/json")
            .content("{\"fromAccountId\":"+a+",\"toAccountId\":"+mine+",\"amount\":100}"))
            .andExpect(status().isNotFound());
        mvc.perform(post("/api/accounts/deposit").header("Authorization",bearer).contentType("application/json")
            .content("{\"accountId\":"+mine+",\"amount\":0.001}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/accounts/deposit").header("Authorization",bearer).contentType("application/json")
            .content("{\"accountId\":"+mine+",\"amount\":100}")).andExpect(status().isOk());
        mvc.perform(post("/api/accounts/transfer").header("Authorization",bearer).contentType("application/json")
            .content("{\"fromAccountId\":"+mine+",\"toAccountId\":"+a+",\"amount\":100}"))
            .andExpect(status().isOk());
        assertEquals(new BigDecimal("1100.00"), bank.get(a).getBalance());
    }
}
