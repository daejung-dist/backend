package shop.daejung.daejungdistbackend.modules.order.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// 고객 취소와 관리자 처리가 동시에 들어와 한쪽이 밀리면 500 대신 상태가 바뀌었다고 알린다.
// 주문 컨트롤러(고객·관리자)에만 적용한다
@RestControllerAdvice(basePackageClasses = OrderExceptionHandler.class)
public class OrderExceptionHandler {
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<Void> handleConcurrentUpdate() {
        return ResponseEntity.status(HttpStatus.CONFLICT).build();
    }
}
