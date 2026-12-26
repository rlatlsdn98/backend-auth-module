package swkim.mainmodule.domain.user;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import swkim.mainmodule.domain.user.exception.AccountSuspendedException;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
public class UserServiceTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final String issuer = "https://example.invalid";
    private final String subject = UUID.randomUUID().toString();

    @AfterEach
    void tearDown() {
        jdbcTemplate.update(
                "DELETE FROM users WHERE issuer = ? AND subject = ?",
                issuer, subject
        );
    }

    @Test
    void 신규_사용자_가입() {
        // given
        String email = "test@example.com";
        String displayName = "테스트";

        // when
        User user = userService.loginOrRegister(issuer, subject, email, displayName);

        // then
        assertThat(user.getId()).isNotNull();
        assertThat(user.getEmail()).isEqualTo(email);
        assertThat(user.getDisplayName()).isEqualTo(displayName);
        assertThat(user.getRole()).isEqualTo(UserRole.USER);
        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.getLastLoginAt()).isNotNull();
    }

    @Test
    void 기존_사용자_재로그인() {
        // given
        User firstUser = userService.loginOrRegister(
                issuer, subject, "first@example.com", "기존이름"
        );

        // when
        User secondUser = userService.loginOrRegister(
                issuer, subject, "second@example.com", "변경이름"
        );

        // then
        User savedUser = userRepository
                .findByIssuerAndSubject(issuer, subject)
                .orElseThrow();

        assertThat(secondUser.getId()).isEqualTo(firstUser.getId());
        assertThat(savedUser.getEmail()).isEqualTo("second@example.com");
        assertThat(savedUser.getDisplayName()).isEqualTo("변경이름");
    }

    @Test
    void 정지_계정_로그인_차단() {
        // given
        User user = userService.loginOrRegister(
                issuer, subject, "test@example.com", "테스트"
        );

        jdbcTemplate.update(
                "UPDATE users SET status = 'SUSPENDED' WHERE id = ?",
                user.getId()
        );

        // when & then
        assertThatThrownBy(() ->
                userService.loginOrRegister(
                        issuer, subject, "test@example.com", "테스트"
                )
        )
                .isInstanceOf(AccountSuspendedException.class)
                .hasMessage("정지된 계정입니다.");
    }
}
