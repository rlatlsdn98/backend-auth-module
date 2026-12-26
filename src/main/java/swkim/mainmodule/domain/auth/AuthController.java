package swkim.mainmodule.domain.auth;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import swkim.mainmodule.domain.auth.dto.AuthMeResponse;
import swkim.mainmodule.domain.auth.dto.CsrfResponse;
import swkim.mainmodule.domain.user.User;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    @GetMapping("/me")
    public ResponseEntity<AuthMeResponse> me(
        @RequestAttribute("currentUser") User currentUser
    ) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(AuthMeResponse.from(currentUser));
    }

    @GetMapping("/csrf")
    public ResponseEntity<CsrfResponse> csrf(CsrfToken csrfToken) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(CsrfResponse.from(csrfToken));
    }


}
