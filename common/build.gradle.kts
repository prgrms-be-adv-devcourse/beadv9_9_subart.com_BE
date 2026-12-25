plugins {
    id("java")
}

group = "com.subart"
version = "0.0.1-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    // Spring은 이 모듈을 쓰는 서비스가 가져온다. 여기서는 컴파일에만 쓴다.
    // implementation으로 두면 게이트웨이(WebFlux)가 common을 쓸 때 Spring MVC가 딸려 간다.
    compileOnly("org.springframework.boot:spring-boot-autoconfigure")
    compileOnly("org.springframework:spring-webmvc")
    compileOnly("jakarta.servlet:jakarta.servlet-api")

    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.assertj:assertj-core")
    // 오류 응답을 실제 서버로 띄워 확인하는 테스트에 쓴다
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc")
    testImplementation("org.springframework.boot:spring-boot-starter-validation")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}