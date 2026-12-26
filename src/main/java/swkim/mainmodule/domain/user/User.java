package swkim.mainmodule.domain.user;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import swkim.mainmodule.global.entity.BaseTimeEntity;

import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "users", uniqueConstraints = {
        @UniqueConstraint(
                name = "uk_users_issuer_subject",
                columnNames = {"issuer", "subject"}
        )
})
public class User extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255, updatable = false)
    private String issuer;

    @Column(nullable = false, length = 255, updatable = false)
    private String subject;

    @Column(nullable = false, length = 320)
    private String email;

    @Column(name = "display_name", length = 120)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "varchar(20)")
    private UserRole role = UserRole.USER;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "varchar(20)")
    private UserStatus status = UserStatus.ACTIVE;

    @Column(name = "last_login_at", nullable = false)
    private LocalDateTime lastLoginAt;

    public static User create(String issuer, String subject, String email, String displayName, LocalDateTime loginAt) {
        User user = new User();

        user.issuer = issuer;
        user.subject = subject;
        user.email = email;
        user.displayName = displayName;
        user.lastLoginAt = loginAt;

        return user;
    }

    public void updateLoginInfo(String email, String displayName, LocalDateTime loginAt) {
        this.email = email;
        this.displayName = displayName;
        this.lastLoginAt = loginAt;
    }
}
