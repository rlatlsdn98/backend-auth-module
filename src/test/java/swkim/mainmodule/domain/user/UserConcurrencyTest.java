package swkim.mainmodule.domain.user;

import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.jpa.properties.hibernate.session_factory.statement_inspector="
                + "swkim.mainmodule.domain.user.UserConcurrencyTest$InsertGate"
})
public class UserConcurrencyTest {
    @Autowired
    UserService service;
    @Autowired
    JdbcTemplate jdbc;

    public static class InsertGate implements StatementInspector {
        static volatile CountDownLatch ready;
        public String inspect(String sql) {
            if (sql.startsWith("insert into users")) {
                ready.countDown();
                try {
                    if (!ready.await(10, TimeUnit.SECONDS)) throw new AssertionError("INSERT timeout");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(e);
                }
            }
            return sql;
        }
    }

    @RepeatedTest(3)
    void simultaneousRegistration() throws Exception {
        String issuer = "https://example.invalid";
        String subject = UUID.randomUUID().toString();
        InsertGate.ready = new CountDownLatch(2);
        Callable<Long> login = () -> service.loginOrRegister(issuer, subject, "race@example.org", "test").getId();
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(login);
            var second = pool.submit(login);
            long id = first.get(20, TimeUnit.SECONDS);
            assertThat(second.get(20, TimeUnit.SECONDS)).isEqualTo(id);
            assertThat(InsertGate.ready.getCount()).isZero();
            assertThat(jdbc.queryForList("select id from users where issuer=? and subject=?", Long.class, issuer, subject))
                    .containsExactly(id);
        } finally {
            jdbc.update("delete from users where issuer=? and subject=?", issuer, subject);
        }
    }
}
