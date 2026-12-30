package com.subart.payment;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

// 주문과 결제의 의존 방향. order → payment 한 방향만 허용한다(docs/order/spec.md 7장).
// 결제가 주문에 알릴 것은 Spring Event로 발행하고 주문이 받는다.
class PaymentDependencyTest {

    @Test
    @DisplayName("결제 패키지는 주문 패키지를 쓰지 않는다")
    void paymentDoesNotDependOnOrder() {
        JavaClasses classes = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("com.subart");

        noClasses().that().resideInAPackage("com.subart.payment..")
            .should().dependOnClassesThat().resideInAPackage("com.subart.order..")
            .allowEmptyShould(false)        // 검사할 결제 클래스를 하나도 못 읽으면 실패한다
            .check(classes);
    }
}
