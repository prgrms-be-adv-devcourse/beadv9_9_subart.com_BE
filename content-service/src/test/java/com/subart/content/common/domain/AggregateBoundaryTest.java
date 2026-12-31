package com.subart.content.common.domain;

import com.subart.content.music.domain.MusicArtist;
import com.subart.content.music.domain.MusicAudioRendition;
import com.subart.content.music.domain.MusicAudioVersion;
import com.subart.content.music.domain.MusicGenre;
import com.subart.content.music.domain.MusicPlaybackEligibility;
import com.subart.content.music.domain.MusicPlaybackGrant;
import com.subart.content.music.domain.MusicRelease;
import com.subart.content.music.domain.MusicReleaseTrack;
import com.subart.content.music.domain.MusicRightsDeclaration;
import com.subart.content.music.domain.MusicTrack;
import com.subart.content.music.domain.MusicTrackCredit;
import com.subart.content.music.domain.MusicTrackPriceVersion;
import com.subart.content.novel.domain.NovelChangeHistory;
import com.subart.content.novel.domain.NovelGenre;
import com.subart.content.novel.domain.NovelReadingEligibility;
import com.subart.content.novel.domain.NovelSeason;
import com.subart.content.novel.domain.NovelSeries;
import com.subart.content.novel.domain.NovelTag;
import com.subart.content.novel.domain.NovelUnit;
import com.subart.content.novel.domain.NovelUnitVersion;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.OneToMany;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.AnnotatedBeanDefinition;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.ResolvableType;
import org.springframework.data.repository.Repository;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

// 애그리거트 경계. 음악과 소설 domain의 상태는 애그리거트 루트의 메서드로만 바뀌어야 한다.
// 밖에서 바꿀 길이 열려 있는지만 본다. setter, 그대로 내준 컬렉션과 배열, 자식 엔터티를 직접 만들거나 고치는 길,
// 다른 애그리거트를 객체로 붙잡는 참조, 루트가 아닌 엔터티의 저장소다.
// 애그리거트마다의 규칙(불변식)은 여기서 보지 않는다. MusicArtistTest, NovelSeriesTest처럼 애그리거트별 테스트가 본다.
class AggregateBoundaryTest {

    private static final List<String> PACKAGES = List.of("com.subart.content.music", "com.subart.content.novel");
    private static final List<String> DOMAIN_PACKAGES = List.of("com.subart.content.music.domain", "com.subart.content.novel.domain");

    // 애그리거트 루트와 그 안의 엔터티. 엔터티를 새로 만들면 여기에 넣어야 이 테스트가 통과한다.
    private static final Map<Class<?>, Set<Class<?>>> AGGREGATES = Map.ofEntries(
        Map.entry(MusicGenre.class, Set.of()),
        Map.entry(MusicArtist.class, Set.of()),
        Map.entry(MusicTrack.class, Set.of(MusicTrackCredit.class, MusicTrackPriceVersion.class)),
        Map.entry(MusicAudioVersion.class, Set.of(MusicAudioRendition.class, MusicRightsDeclaration.class)),
        Map.entry(MusicRelease.class, Set.of(MusicReleaseTrack.class)),
        Map.entry(MusicPlaybackEligibility.class, Set.of()),
        Map.entry(MusicPlaybackGrant.class, Set.of()),
        Map.entry(NovelGenre.class, Set.of()),
        Map.entry(NovelTag.class, Set.of()),
        Map.entry(NovelSeries.class, Set.of(NovelSeason.class)),
        Map.entry(NovelUnit.class, Set.of()),
        Map.entry(NovelUnitVersion.class, Set.of()),
        Map.entry(NovelReadingEligibility.class, Set.of()),
        Map.entry(NovelChangeHistory.class, Set.of()));

    private static final Set<String> OBJECT_METHODS = Set.of("equals", "hashCode", "toString", "canEqual");

    @Test
    @DisplayName("모든 엔터티는 애그리거트 하나에만 속한다")
    void everyEntityBelongsToOneAggregate() {
        List<Class<?>> listed = AGGREGATES.entrySet().stream()
            .flatMap(aggregate -> Stream.concat(Stream.of(aggregate.getKey()), aggregate.getValue().stream()))
            .toList();

        assertThat(listed).doesNotHaveDuplicates().containsExactlyInAnyOrderElementsOf(entities());
    }

    @Test
    @DisplayName("엔터티와 값 객체에 공개 필드와 setter가 없다")
    void noPublicFieldsOrSetters() {
        List<String> violations = new ArrayList<>();
        for (Class<?> type : persistentTypes()) {
            for (Field field : instanceFields(type)) {
                if (!Modifier.isPrivate(field.getModifiers())) {
                    violations.add(type.getSimpleName() + "." + field.getName() + " 필드가 private이 아니다");
                }
            }
            for (Method method : publicInstanceMethods(type)) {
                if (method.getName().startsWith("set")) {
                    violations.add(type.getSimpleName() + "." + method.getName() + "() setter가 있다");
                }
            }
        }

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("루트는 공개 생성자가 없다. 팩토리로만 만든다")
    void rootsHaveNoPublicConstructor() {
        List<String> violations = AGGREGATES.keySet().stream()
            .filter(root -> root.getConstructors().length > 0)
            .map(root -> root.getSimpleName() + "에 공개 생성자가 있다")
            .toList();

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("자식 엔터티는 밖에서 만들 수도 고칠 수도 없다. 공개 생성자, 공개 팩토리, 값을 받는 공개 메서드가 없다. 묻기만 하는 is 메서드는 값을 받아도 된다")
    void childrenAreCreatedAndChangedOnlyInsideAggregate() {
        List<String> violations = new ArrayList<>();
        for (Class<?> child : children()) {
            if (child.getConstructors().length > 0) {
                violations.add(child.getSimpleName() + "에 공개 생성자가 있다");
            }
            for (Method method : child.getDeclaredMethods()) {
                if (!Modifier.isPublic(method.getModifiers()) || method.isSynthetic() || OBJECT_METHODS.contains(method.getName())) {
                    continue;
                }
                if (Modifier.isStatic(method.getModifiers())) {
                    violations.add(child.getSimpleName() + "." + method.getName() + "() 공개 정적 메서드가 있다");
                } else if (!isQuestion(method) && (method.getParameterCount() > 0 || method.getReturnType() == void.class)) {
                    violations.add(child.getSimpleName() + "." + method.getName() + "() 밖에서 상태를 바꿀 수 있는 공개 메서드다");
                }
            }
        }

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("값 객체는 바뀌지 않는다. 반환값이 없는 공개 메서드가 없다")
    void valueObjectsHaveNoMutators() {
        List<String> violations = new ArrayList<>();
        for (Class<?> valueObject : domainTypes(Embeddable.class)) {
            for (Method method : publicInstanceMethods(valueObject)) {
                if (method.getReturnType() == void.class) {
                    violations.add(valueObject.getSimpleName() + "." + method.getName() + "() 값 객체를 바꾸는 메서드다");
                }
            }
        }

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("컬렉션은 읽기 전용으로, 배열은 복사해서 내준다")
    void collectionsAndArraysAreNotLeaked() throws Exception {
        List<String> violations = new ArrayList<>();
        for (Class<?> type : concretePersistentTypes()) {
            Object instance = newInstance(type);
            for (Field field : instanceFields(type)) {            // 배열 필드는 값을 채워 두고 getter가 같은 배열을 내주는지 본다
                if (field.getType().isArray()) {
                    field.setAccessible(true);
                    field.set(instance, Array.newInstance(field.getType().getComponentType(), 1));
                }
            }
            for (Method getter : publicInstanceMethods(type)) {
                if (getter.getParameterCount() > 0 || getter.getReturnType() == void.class) {      // 내주는 것이 없는 메서드는 보지 않는다
                    continue;
                }
                Object value = getter.invoke(instance);
                String name = type.getSimpleName() + "." + getter.getName() + "()";
                if (value instanceof Collection<?> collection && !rejectsAdd(collection)) {
                    violations.add(name + " 컬렉션을 고칠 수 있는 채로 내준다");
                } else if (value instanceof Map<?, ?> map && !rejectsPut(map)) {
                    violations.add(name + " 맵을 고칠 수 있는 채로 내준다");
                } else if (value != null && value.getClass().isArray() && isBackingArray(instance, value)) {
                    violations.add(name + " 안의 배열을 그대로 내준다");
                }
            }
        }

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("다른 애그리거트는 식별자로만 가리킨다. 엔터티를 객체로 가리키는 것은 같은 애그리거트 안에서만 한다")
    void otherAggregatesAreReferencedByIdOnly() {
        List<String> violations = new ArrayList<>();
        AGGREGATES.forEach((root, children) -> {
            Set<Class<?>> members = new LinkedHashSet<>(children);
            members.add(root);
            for (Class<?> member : members) {
                for (Field field : instanceFields(member)) {
                    for (Class<?> referenced : classesIn(field.getGenericType())) {
                        if (referenced.isAnnotationPresent(Entity.class) && !members.contains(referenced)) {
                            violations.add(member.getSimpleName() + "." + field.getName() + "이 다른 애그리거트의 "
                                + referenced.getSimpleName() + "를 객체로 가리킨다");
                        }
                    }
                }
            }
        });

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("자식 엔터티는 루트가 가진 목록으로만 저장된다. 루트의 목록은 저장을 자식에게 전파하고 자식은 루트를 가리킨다")
    void childrenArePersistedThroughRoot() {
        List<String> violations = new ArrayList<>();
        AGGREGATES.forEach((root, children) -> {
            for (Class<?> child : children) {
                boolean cascaded = instanceFields(root).stream().anyMatch(field -> {
                    OneToMany oneToMany = field.getAnnotation(OneToMany.class);
                    return oneToMany != null && !oneToMany.mappedBy().isEmpty() && classesIn(field.getGenericType()).contains(child)
                        && (Arrays.asList(oneToMany.cascade()).contains(CascadeType.ALL)
                            || Arrays.asList(oneToMany.cascade()).contains(CascadeType.PERSIST));
                });
                boolean pointsToRoot = instanceFields(child).stream()
                    .anyMatch(field -> field.isAnnotationPresent(ManyToOne.class) && field.getType() == root);
                if (!cascaded) {
                    violations.add(root.getSimpleName() + "에 " + child.getSimpleName() + " 목록(@OneToMany, mappedBy, 저장 전파)이 없다");
                }
                if (!pointsToRoot) {
                    violations.add(child.getSimpleName() + "가 루트 " + root.getSimpleName() + "를 가리키지 않는다");
                }
            }
        });

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("저장소는 루트에만 있다. 자식 엔터티를 따로 읽거나 저장하는 저장소가 없다")
    void repositoriesExistOnlyForRoots() {
        List<String> violations = new ArrayList<>();
        for (Class<?> type : typesIn(PACKAGES)) {
            if (!type.isInterface()) {
                continue;
            }
            if (Repository.class.isAssignableFrom(type)) {                  // Spring Data 저장소
                Class<?> managed = ResolvableType.forClass(type).as(Repository.class).getGeneric(0).resolve();
                if (!AGGREGATES.containsKey(managed)) {
                    violations.add(type.getSimpleName() + "가 루트가 아닌 " + (managed == null ? "알 수 없는 타입" : managed.getSimpleName()) + "의 저장소다");
                }
            } else if (DOMAIN_PACKAGES.contains(type.getPackageName()) && type.getSimpleName().endsWith("Repository")) {   // domain의 저장소 인터페이스
                for (Method method : type.getDeclaredMethods()) {
                    Stream.concat(Stream.of(method.getGenericReturnType()), Arrays.stream(method.getGenericParameterTypes()))
                        .flatMap(signatureType -> classesIn(signatureType).stream())
                        .filter(used -> used.isAnnotationPresent(Entity.class) && !AGGREGATES.containsKey(used))
                        .forEach(used -> violations.add(type.getSimpleName() + "." + method.getName() + "()가 루트가 아닌 "
                            + used.getSimpleName() + "를 주고받는다"));
                }
            }
        }

        assertThat(violations).isEmpty();
    }

    // ---- 도우미

    private static List<Class<?>> entities() {
        return domainTypes(Entity.class);
    }

    private static List<Class<?>> children() {
        return AGGREGATES.values().stream().flatMap(Set::stream).toList();
    }

    // 엔터티, 값 객체, 엔터티의 공통 부모
    private static List<Class<?>> persistentTypes() {
        return typesIn(DOMAIN_PACKAGES).stream()
            .filter(type -> type.isAnnotationPresent(Entity.class) || type.isAnnotationPresent(Embeddable.class)
                || type.isAnnotationPresent(MappedSuperclass.class))
            .toList();
    }

    private static List<Class<?>> concretePersistentTypes() {
        return persistentTypes().stream().filter(type -> !Modifier.isAbstract(type.getModifiers())).toList();
    }

    private static List<Class<?>> domainTypes(Class<? extends java.lang.annotation.Annotation> annotation) {
        return typesIn(DOMAIN_PACKAGES).stream().filter(type -> type.isAnnotationPresent(annotation)).toList();
    }

    // 패키지들과 그 아래의 모든 타입. 인터페이스와 추상 클래스도 넣는다
    private static List<Class<?>> typesIn(List<String> basePackages) {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false) {
            @Override
            protected boolean isCandidateComponent(AnnotatedBeanDefinition definition) {
                return definition.getMetadata().isIndependent();
            }
        };
        scanner.addIncludeFilter((reader, factory) -> true);
        return basePackages.stream()
            .flatMap(basePackage -> scanner.findCandidateComponents(basePackage).stream())
            .map(BeanDefinition::getBeanClassName)
            .filter(name -> !name.endsWith("package-info"))
            .<Class<?>>map(AggregateBoundaryTest::load)
            .toList();
    }

    private static Class<?> load(String name) {
        try {
            return Class.forName(name, false, AggregateBoundaryTest.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    // 예: NovelSeason.isFree(회차 번호). 참인지 거짓인지만 답한다
    private static boolean isQuestion(Method method) {
        return method.getName().startsWith("is") && method.getReturnType() == boolean.class;
    }

    private static List<Field> instanceFields(Class<?> type) {
        return Arrays.stream(type.getDeclaredFields())
            .filter(field -> !Modifier.isStatic(field.getModifiers()) && !field.isSynthetic())
            .toList();
    }

    private static List<Method> publicInstanceMethods(Class<?> type) {
        return Arrays.stream(type.getDeclaredMethods())
            .filter(method -> Modifier.isPublic(method.getModifiers()) && !Modifier.isStatic(method.getModifiers())
                && !method.isSynthetic() && !OBJECT_METHODS.contains(method.getName()))
            .toList();
    }

    private static Object newInstance(Class<?> type) throws Exception {
        Constructor<?> constructor = type.getDeclaredConstructor();     // JPA가 쓰는 기본 생성자
        constructor.setAccessible(true);
        return constructor.newInstance();
    }

    @SuppressWarnings("unchecked")
    private static boolean rejectsAdd(Collection<?> collection) {
        try {
            ((Collection<Object>) collection).add(null);
            return false;
        } catch (UnsupportedOperationException e) {
            return true;
        }
    }

    @SuppressWarnings("unchecked")
    private static boolean rejectsPut(Map<?, ?> map) {
        try {
            ((Map<Object, Object>) map).put(null, null);
            return false;
        } catch (UnsupportedOperationException e) {
            return true;
        }
    }

    private static boolean isBackingArray(Object instance, Object returned) throws IllegalAccessException {
        for (Field field : instanceFields(instance.getClass())) {
            field.setAccessible(true);
            if (field.get(instance) == returned) {
                return true;
            }
        }
        return false;
    }

    // 타입에 들어 있는 클래스들. List<MusicTrackCredit>이면 List와 MusicTrackCredit이다
    private static Set<Class<?>> classesIn(Type type) {
        Set<Class<?>> classes = new LinkedHashSet<>();
        if (type instanceof Class<?> raw) {
            classes.add(raw.isArray() ? raw.getComponentType() : raw);
        } else if (type instanceof ParameterizedType parameterized) {
            classes.addAll(classesIn(parameterized.getRawType()));
            for (Type argument : parameterized.getActualTypeArguments()) {
                classes.addAll(classesIn(argument));
            }
        }
        return classes;
    }
}
