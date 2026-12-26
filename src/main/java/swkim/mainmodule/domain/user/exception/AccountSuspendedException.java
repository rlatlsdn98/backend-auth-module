package swkim.mainmodule.domain.user.exception;

import swkim.mainmodule.global.exception.BusinessException;
import swkim.mainmodule.global.exception.ErrorCode;

public class AccountSuspendedException extends BusinessException {

    public AccountSuspendedException() {
        super(ErrorCode.ACCESS_DENIED, "정지된 계정입니다.");
    }
}
