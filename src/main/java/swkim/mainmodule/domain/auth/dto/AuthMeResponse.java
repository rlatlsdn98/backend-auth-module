package swkim.mainmodule.domain.auth.dto;

import swkim.mainmodule.domain.user.User;
import swkim.mainmodule.domain.user.UserRole;

public record AuthMeResponse(
        String displayName,
        String email,
        UserRole role
) {

    public static AuthMeResponse from(User user) {
        return new AuthMeResponse(
                user.getDisplayName(),
                user.getEmail(),
                user.getRole()
        );
    }
}
