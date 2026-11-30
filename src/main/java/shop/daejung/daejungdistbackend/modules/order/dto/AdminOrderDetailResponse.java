package shop.daejung.daejungdistbackend.modules.order.dto;

import shop.daejung.daejungdistbackend.modules.order.config.DepositAccount;
import shop.daejung.daejungdistbackend.modules.order.domain.Order;
import shop.daejung.daejungdistbackend.modules.order.domain.RefundAccount;
import shop.daejung.daejungdistbackend.modules.user.domain.User;

// 고객용 상세에 관리자만 필요한 값을 더한다. 환불 이체를 해야 하므로 계좌번호는 전체를 보여 준다
public record AdminOrderDetailResponse(
        OrderDetailResponse order,
        RefundAccountDetail refundAccount,
        Orderer orderer
) {
    public static AdminOrderDetailResponse of(Order order, DepositAccount depositAccount, User user) {
        return new AdminOrderDetailResponse(
                OrderDetailResponse.of(order, depositAccount),
                RefundAccountDetail.from(order.getRefundAccount()),
                Orderer.from(user)
        );
    }

    public record RefundAccountDetail(String bankName, String accountNumber, String accountHolder) {
        static RefundAccountDetail from(RefundAccount account) {
            if (account == null || account.getAccountNumber() == null) {
                return null;
            }
            return new RefundAccountDetail(account.getBankName(), account.getAccountNumber(), account.getAccountHolder());
        }
    }

    // 주문자에게 연락할 때 쓴다. 탈퇴한 회원이면 null이다
    public record Orderer(String name, String email, String phoneNumber) {
        static Orderer from(User user) {
            if (user == null) {
                return null;
            }
            return new Orderer(user.getName(), user.getEmail(), user.getPhoneNumber());
        }
    }
}
