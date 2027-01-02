package com.subart.content.music.infrastructure;

import com.subart.common.event.ServiceName;
import com.subart.content.common.domain.AiDisclosure;
import com.subart.content.common.domain.InboxConsumer;
import com.subart.content.common.domain.InboxEventType;
import com.subart.content.common.domain.InboxStatus;
import com.subart.content.music.domain.Currency;
import com.subart.content.music.domain.MusicAudioRejectionReason;
import com.subart.content.music.domain.MusicAudioVersionStatus;
import com.subart.content.music.domain.MusicCreditRole;
import com.subart.content.music.domain.MusicDuplicateReviewStatus;
import com.subart.content.music.domain.MusicEligibilitySource;
import com.subart.content.music.domain.MusicEligibilityStatus;
import com.subart.content.music.domain.MusicPlaybackScope;
import com.subart.content.music.domain.MusicPublicationStatus;
import com.subart.content.music.domain.MusicReleaseType;
import com.subart.content.music.domain.MusicRenditionKind;
import com.subart.content.music.domain.MusicTrustSociety;
import com.subart.content.novel.domain.NovelEligibilityStatus;
import com.subart.content.novel.domain.NovelHistoryAction;
import com.subart.content.novel.domain.NovelHistoryActor;
import com.subart.content.novel.domain.NovelHistoryTarget;
import com.subart.content.novel.domain.NovelPublicationStatus;
import com.subart.content.novel.domain.NovelSerializationStatus;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.metamodel.Attribute;
import jakarta.persistence.metamodel.ManagedType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import javax.sql.DataSource;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

// 실제 PostgreSQL에 Flyway 마이그레이션을 적용하고, 만들어진 스키마가 엔터티와 Java enum에 맞는지 본다.
//
// - Docker가 떠 있어야 한다. 테스트가 PostgreSQL 17 컨테이너를 띄우고 끝나면 지운다.
// - config-server와 Eureka 없이 돌도록 두 기능은 끈다. ddl-auto는 config-server가 주던 값이라 여기서 다시 준다.
// - 컨텍스트가 뜨는 것 자체가 첫 번째 검사다. validate라서 엔터티와 테이블이 다르면 뜨지 않고 모든 테스트가 실패한다.
@Testcontainers
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class MusicSchemaMigrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    // enum 컬럼(테이블.컬럼)과 그 값의 기준인 Java enum. CHECK 이름은 ck_<테이블>_<컬럼>이다.
    // enum 컬럼을 더하면 새 마이그레이션 파일에 CHECK를 넣고 이 목록에도 한 줄 더한다.
    private static final Map<String, Class<? extends Enum<?>>> ENUM_COLUMNS = enumColumns();

    @Autowired
    private DataSource dataSource;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    @DisplayName("엔터티와 테이블이 맞는지 검사하는 validate로 떠 있다")
    void startsWithSchemaValidation() {
        assertThat(entityManagerFactory.getProperties().get("hibernate.hbm2ddl.auto")).isEqualTo("validate");
    }

    @Test
    @DisplayName("db/migration의 SQL 파일이 하나도 빠지지 않고 적용된다")
    void appliesEveryMigrationFile() throws IOException, SQLException {
        List<String> files = new ArrayList<>();
        for (Resource resource : new PathMatchingResourcePatternResolver().getResources("classpath:db/migration/*.sql")) {
            files.add(resource.getFilename());
        }
        List<String> applied = queryStrings("select script from flyway_schema_history where success");
        Collections.sort(files);
        Collections.sort(applied);

        assertThat(files).isNotEmpty();
        assertThat(applied).isEqualTo(files);
    }

    @Test
    @DisplayName("enum 컬럼의 CHECK 허용값이 Java enum의 값과 같다")
    void checkValuesMatchJavaEnums() throws SQLException {
        for (Map.Entry<String, Class<? extends Enum<?>>> column : ENUM_COLUMNS.entrySet()) {
            String constraint = "ck_" + column.getKey().replace('.', '_');
            List<String> definitions = queryStrings(
                    "select pg_get_constraintdef(oid) from pg_constraint where conname = ?", constraint);
            List<String> javaValues = new ArrayList<>();
            for (Enum<?> value : column.getValue().getEnumConstants()) javaValues.add(value.name());

            assertThat(definitions).as("CHECK %s", constraint).hasSize(1);
            assertThat(quotedValues(definitions.get(0))).as("CHECK %s", constraint)
                    .containsExactlyInAnyOrderElementsOf(javaValues);
        }
    }

    @Test
    @DisplayName("엔터티의 enum 속성을 하나도 빠뜨리지 않고 검사한다")
    void listsEveryEnumAttribute() {
        int enumAttributes = 0;
        for (ManagedType<?> type : entityManagerFactory.getMetamodel().getManagedTypes()) {
            for (Attribute<?, ?> attribute : type.getDeclaredAttributes()) {
                if (attribute.getJavaType().isEnum()) enumAttributes++;
            }
        }

        assertThat(enumAttributes).isEqualTo(ENUM_COLUMNS.size());
    }

    @Test
    @DisplayName("장르 초기 목록 15개가 표시 순서대로 활성 상태로 들어 있다")
    void seedsGenres() throws SQLException {
        List<String> codes = queryStrings("select code from music_genre where is_active order by sort_order");

        assertThat(codes).isEqualTo(List.of(
                "indie_rock", "indie_pop", "folk", "rock", "pop", "ballad", "rnb_soul", "hiphop",
                "electronic", "ambient", "jazz", "classical", "gugak", "ost", "etc"));
        assertThat(queryStrings("select code from music_genre")).hasSize(15);
        assertThat(queryStrings("select code from music_genre order by id")).isEqualTo(codes);     // id는 넣은 순서대로 1부터 붙는다
    }

    private static Map<String, Class<? extends Enum<?>>> enumColumns() {
        Map<String, Class<? extends Enum<?>>> columns = new LinkedHashMap<>();
        columns.put("music_release.release_type", MusicReleaseType.class);
        columns.put("music_release.status", MusicPublicationStatus.class);
        columns.put("music_track.ai_disclosure", AiDisclosure.class);
        columns.put("music_track.status", MusicPublicationStatus.class);
        columns.put("music_track_credit.role", MusicCreditRole.class);
        columns.put("music_track_price_version.currency", Currency.class);
        columns.put("music_audio_version.status", MusicAudioVersionStatus.class);
        columns.put("music_audio_version.duplicate_review_status", MusicDuplicateReviewStatus.class);
        columns.put("music_audio_version.rejection_reason", MusicAudioRejectionReason.class);
        columns.put("music_audio_rendition.kind", MusicRenditionKind.class);
        columns.put("music_rights_declaration.trust_society", MusicTrustSociety.class);
        columns.put("music_playback_eligibility.source", MusicEligibilitySource.class);
        columns.put("music_playback_eligibility.status", MusicEligibilityStatus.class);
        columns.put("music_playback_grant.scope", MusicPlaybackScope.class);
        columns.put("novel_series.serialization_status", NovelSerializationStatus.class);
        columns.put("novel_unit.status", NovelPublicationStatus.class);
        columns.put("novel_unit_version.ai_disclosure", AiDisclosure.class);
        columns.put("novel_change_history.target_type", NovelHistoryTarget.class);
        columns.put("novel_change_history.action", NovelHistoryAction.class);
        columns.put("novel_change_history.actor_type", NovelHistoryActor.class);
        columns.put("novel_reading_eligibility.status", NovelEligibilityStatus.class);
        columns.put("inbox_event.consumer", InboxConsumer.class);
        columns.put("inbox_event.source_service", ServiceName.class);
        columns.put("inbox_event.event_type", InboxEventType.class);
        columns.put("inbox_event.status", InboxStatus.class);
        return columns;
    }

    // CHECK 정의에서 작은따옴표로 싸인 값을 적힌 순서대로 꺼낸다.
    // PostgreSQL은 IN 목록을 = ANY (ARRAY['A'::character varying, ...])로, 값이 하나면 = 'A'::text로 돌려준다.
    private static List<String> quotedValues(String constraintDefinition) {
        List<String> values = new ArrayList<>();
        Matcher matcher = Pattern.compile("'([^']*)'::").matcher(constraintDefinition);
        while (matcher.find()) values.add(matcher.group(1));
        return values;
    }

    private List<String> queryStrings(String sql, Object... parameters) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) statement.setObject(i + 1, parameters[i]);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<String> rows = new ArrayList<>();
                while (resultSet.next()) rows.add(resultSet.getString(1));
                return rows;
            }
        }
    }
}
