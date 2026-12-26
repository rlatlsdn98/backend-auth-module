package swkim.mainmodule.domain.user;


import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.swing.text.html.Option;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserTransactionService userTransactionService;
    private final UserRepository userRepository;

    public User loginOrRegister(String issuer, String subject, String email, String displayName) {
        try {
            return userTransactionService.loginOrRegister(issuer, subject, email, displayName);
        }catch (DataIntegrityViolationException e) {
            if (!isDuplicateUser(e)) {
                throw e;
            }

            return userTransactionService.loginExistingUser(issuer, subject, email, displayName);
        }
    }

    private boolean isDuplicateUser(DataIntegrityViolationException e) {
        Throwable cause = e;

        while (cause != null) {
            if (cause instanceof ConstraintViolationException violation) {
                String constraintName = violation.getConstraintName();

                return violation.getSQLException().getErrorCode() == 1062
                        && constraintName != null
                        && (constraintName.equals("uk_users_issuer_subject") || constraintName.endsWith(".uk_users_issuer_subject"));
            }
            cause = cause.getCause();
        }
        return false;
    }

    @Transactional(readOnly = true)
    public Optional<User> findActiveUser(String issuer, String subject) {
        return userRepository.findByIssuerAndSubject(issuer, subject).filter(user -> user.getStatus() == UserStatus.ACTIVE);
    }

}
