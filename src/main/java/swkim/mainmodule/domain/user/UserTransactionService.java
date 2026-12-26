package swkim.mainmodule.domain.user;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import swkim.mainmodule.domain.user.exception.AccountSuspendedException;
import swkim.mainmodule.domain.user.exception.UserNotFoundException;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
@RequiredArgsConstructor
public class UserTransactionService {

    private final UserRepository userRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public User loginOrRegister(String issuer, String subject, String email, String displayName) {
        LocalDateTime loginAt = LocalDateTime.now(ZoneOffset.UTC);

        return userRepository.findByIssuerAndSubject(issuer, subject).map(user -> updateUser(
                user, email, displayName, loginAt
        )).orElseGet(() -> {
            User user = User.create(issuer, subject, email, displayName, loginAt);
            return userRepository.save(user);
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public User loginExistingUser(String issuer, String subject, String email, String displayName) {
        User user = userRepository.findByIssuerAndSubject(issuer, subject)
                .orElseThrow(UserNotFoundException::new);

        return updateUser(user, email, displayName, LocalDateTime.now(ZoneOffset.UTC));
    }

    private User updateUser(User user, String email, String displayName, LocalDateTime loginAt) {
        if(user.getStatus() != UserStatus.ACTIVE) {
            throw new AccountSuspendedException();
        }
        user.updateLoginInfo(email, displayName, loginAt);
        return user;
    }

}
