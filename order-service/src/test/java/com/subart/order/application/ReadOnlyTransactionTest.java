package com.subart.order.application;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;

// 서비스의 조회 메서드는 읽기 전용 트랜잭션에서 실행한다.
// 조회인지는 이름으로 가린다. 바이트코드만으로는 읽은 엔터티를 고치는 메서드(변경 감지로 저장된다)를 조회와 구분할 수 없다.
// 그래서 아래 이름으로 시작하지 않는 조회 메서드는 잡지 못한다.
class ReadOnlyTransactionTest {

    private static final String QUERY_NAME = "(get|find|search|list|count|exists|has|is)([A-Z].*)?";

    @Test
    @DisplayName("서비스의 조회 메서드에는 @Transactional(readOnly = true)가 있다")
    void queryMethodsAreReadOnly() {
        JavaClasses classes = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("com.subart.order");

        methods().that().areDeclaredInClassesThat().areAnnotatedWith(Service.class)
            .and().areNotPrivate()              // private 메서드에는 @Transactional이 적용되지 않는다
            .and().haveNameMatching(QUERY_NAME)
            .should(beReadOnly())
            .because("붙이지 않을 이유가 있으면 이 테스트에 예외로 넣고 이유를 주석으로 적는다")
            .allowEmptyShould(false)            // 검사할 조회 메서드를 하나도 못 찾으면 실패한다
            .check(classes);
    }

    // 메서드에 붙인 @Transactional이 클래스에 붙인 것보다 우선한다.
    private static ArchCondition<JavaMethod> beReadOnly() {
        return new ArchCondition<>("have @Transactional(readOnly = true)") {
            @Override
            public void check(JavaMethod method, ConditionEvents events) {
                boolean readOnly = method.tryGetAnnotationOfType(Transactional.class)
                    .or(() -> method.getOwner().tryGetAnnotationOfType(Transactional.class))
                    .map(Transactional::readOnly)
                    .orElse(false);
                events.add(new SimpleConditionEvent(method, readOnly,
                    method.getFullName() + "에 @Transactional(readOnly = true)가 없다 " + method.getSourceCodeLocation()));
            }
        };
    }
}
