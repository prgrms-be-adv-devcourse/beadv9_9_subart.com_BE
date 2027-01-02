package com.subart.content.novel.infrastructure;

import com.subart.common.error.BusinessException;
import com.subart.content.common.domain.AiDisclosure;
import com.subart.content.common.domain.StoredObject;
import com.subart.content.novel.domain.InspectedEpub;
import com.subart.content.novel.domain.Money;
import com.subart.content.novel.domain.NovelErrorCode;
import com.subart.content.novel.domain.NovelPublicationStatus;
import com.subart.content.novel.domain.NovelSerializationStatus;
import com.subart.content.novel.domain.NovelSeries;
import com.subart.content.novel.domain.NovelSeriesDetails;
import com.subart.content.novel.domain.NovelSeriesRepository;
import com.subart.content.novel.domain.NovelUnit;
import com.subart.content.novel.domain.NovelUnitRepository;
import com.subart.content.novel.domain.NovelUnitVersion;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// 회차의 공개, 예약, 내리기. 상태가 바뀔 때마다 DB에 저장해 자바의 규칙과 DB의 CHECK가 맞는지도 함께 본다.
// Docker가 떠 있어야 한다. 테스트마다 넣은 데이터는 되돌린다(@Transactional).
@Testcontainers
@Transactional
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class NovelUnitPublicationTest {

    private static final Instant NOW = Instant.parse("2027-01-04T09:00:00Z");
    private static final Instant TOMORROW = Instant.parse("2027-01-05T09:00:00Z");
    private static final Instant NEXT_WEEK = Instant.parse("2027-01-11T09:00:00Z");

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private NovelSeriesRepository novelSeriesRepository;

    @Autowired
    private NovelUnitRepository novelUnitRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private NovelSeries series;
    private NovelUnit unit;                 // 시즌 1의 2화. 작성 중, 700원
    private NovelUnitVersion firstVersion;
    private NovelUnitVersion secondVersion;

    @BeforeEach
    void saveUnitWithTwoVersions() {
        series = NovelSeries.create(7L, new NovelSeriesDetails("달빛 여관", null, 1L, NovelSerializationStatus.ONGOING, false), List.of());
        novelSeriesRepository.save(series);
        unit = saveUnit(2);
        firstVersion = saveVersion(unit, 1);
        secondVersion = saveVersion(unit, 2);
    }

    // ---- 바로 공개

    @Test
    @DisplayName("작성 중인 회차를 공개하면 고른 버전과 처음 공개한 시각이 남고 팔기 시작한다")
    void publishesDraft() {
        unit.publish(firstVersion, NOW);
        novelUnitRepository.save(unit);

        assertEquals(NovelPublicationStatus.PUBLISHED, unit.getStatus());
        assertEquals(firstVersion.getId(), unit.getPublishedVersionId());
        assertEquals(NOW, unit.getPublishedAt());
        assertTrue(unit.isRentable(series.getSeasons().get(0)));
    }

    @Test
    @DisplayName("예약한 회차를 바로 공개해도 예약했던 시각은 남는다")
    void publishesScheduledUnitEarly() {
        unit.schedule(firstVersion, TOMORROW, NOW);
        unit.publish(firstVersion, NOW);
        novelUnitRepository.save(unit);

        assertEquals(NovelPublicationStatus.PUBLISHED, unit.getStatus());
        assertEquals(NOW, unit.getPublishedAt());
        assertEquals(TOMORROW, unit.getScheduledAt());
    }

    @Test
    @DisplayName("공개된 회차는 버전만 바뀌고 처음 공개한 시각은 그대로다")
    void switchesPublishedVersion() {
        unit.publish(firstVersion, NOW);
        unit.publish(secondVersion, TOMORROW);
        novelUnitRepository.save(unit);

        assertEquals(secondVersion.getId(), unit.getPublishedVersionId());
        assertEquals(NOW, unit.getPublishedAt());
    }

    @Test
    @DisplayName("내린 회차를 다시 공개해도 처음 공개한 시각은 그대로다")
    void republishesHiddenUnit() {
        unit.publish(firstVersion, NOW);
        unit.hide();
        unit.publish(firstVersion, TOMORROW);
        novelUnitRepository.save(unit);

        assertEquals(NovelPublicationStatus.PUBLISHED, unit.getStatus());
        assertEquals(NOW, unit.getPublishedAt());
    }

    @Test
    @DisplayName("다른 회차의 버전은 공개할 수 없다")
    void rejectsVersionOfOtherUnit() {
        NovelUnitVersion other = saveVersion(saveUnit(3), 1);

        BusinessException e = assertThrows(BusinessException.class, () -> unit.publish(other, NOW));

        assertEquals(NovelErrorCode.UNIT_VERSION_NOT_FOUND, e.getErrorCode());
        assertEquals(NovelPublicationStatus.DRAFT, unit.getStatus());
    }

    // ---- 독자가 읽을 수 있는지

    @Test
    @DisplayName("공개된 회차만 독자에게 보낸다. 작성 중이거나 예약했거나 내린 회차는 보내지 않는다")
    void isReadableOnlyWhilePublished() {
        assertFalse(unit.isReadable());

        unit.schedule(firstVersion, TOMORROW, NOW);
        assertFalse(unit.isReadable());

        unit.publish(firstVersion, NOW);
        assertTrue(unit.isReadable());

        unit.hide();
        assertFalse(unit.isReadable());
    }

    // ---- 예약

    @Test
    @DisplayName("공개할 버전과 시각을 예약한다. 아직 공개된 것은 아니다")
    void schedulesDraft() {
        unit.schedule(firstVersion, TOMORROW, NOW);
        novelUnitRepository.save(unit);

        assertEquals(NovelPublicationStatus.SCHEDULED, unit.getStatus());
        assertEquals(firstVersion.getId(), unit.getPublishedVersionId());
        assertEquals(TOMORROW, unit.getScheduledAt());
        assertNull(unit.getPublishedAt());
        assertFalse(unit.isRentable(series.getSeasons().get(0)));
    }

    @Test
    @DisplayName("다시 예약하면 시각과 버전이 새 값으로 바뀐다")
    void reschedules() {
        unit.schedule(firstVersion, TOMORROW, NOW);
        unit.schedule(secondVersion, NEXT_WEEK, NOW);
        novelUnitRepository.save(unit);

        assertEquals(secondVersion.getId(), unit.getPublishedVersionId());
        assertEquals(NEXT_WEEK, unit.getScheduledAt());
    }

    @Test
    @DisplayName("지금이나 지난 시각으로는 예약할 수 없다")
    void rejectsPastSchedule() {
        BusinessException e = assertThrows(BusinessException.class, () -> unit.schedule(firstVersion, NOW, NOW));

        assertEquals(NovelErrorCode.SCHEDULED_AT_NOT_FUTURE, e.getErrorCode());
        assertEquals(NovelPublicationStatus.DRAFT, unit.getStatus());
    }

    @Test
    @DisplayName("한 번 공개한 회차는 내린 뒤에도 예약할 수 없다")
    void rejectsSchedulingPublishedUnit() {
        unit.publish(firstVersion, NOW);
        BusinessException published = assertThrows(BusinessException.class, () -> unit.schedule(secondVersion, TOMORROW, NOW));
        unit.hide();
        BusinessException hidden = assertThrows(BusinessException.class, () -> unit.schedule(secondVersion, TOMORROW, NOW));

        assertEquals(NovelErrorCode.UNIT_NOT_PUBLISHABLE, published.getErrorCode());
        assertEquals(NovelErrorCode.UNIT_NOT_PUBLISHABLE, hidden.getErrorCode());
    }

    // ---- 예약 취소

    @Test
    @DisplayName("예약을 취소하면 작성 중으로 돌아가고 버전이 비워진다. 예약했던 시각은 남는다")
    void unschedules() {
        unit.schedule(firstVersion, TOMORROW, NOW);
        unit.unschedule();
        novelUnitRepository.save(unit);

        assertEquals(NovelPublicationStatus.DRAFT, unit.getStatus());
        assertNull(unit.getPublishedVersionId());
        assertEquals(TOMORROW, unit.getScheduledAt());
    }

    @Test
    @DisplayName("예약하지 않은 회차는 예약을 취소할 수 없다")
    void rejectsUnschedulingOthers() {
        BusinessException draft = assertThrows(BusinessException.class, () -> unit.unschedule());
        unit.publish(firstVersion, NOW);
        BusinessException published = assertThrows(BusinessException.class, () -> unit.unschedule());

        assertEquals(NovelErrorCode.UNIT_NOT_SCHEDULED, draft.getErrorCode());
        assertEquals(NovelErrorCode.UNIT_NOT_SCHEDULED, published.getErrorCode());
    }

    // ---- 예약한 시각이 됨

    @Test
    @DisplayName("예약한 시각 전에는 건너뛰고, 시각이 되면 공개한다")
    void publishesWhenDue() {
        unit.schedule(firstVersion, TOMORROW, NOW);

        assertFalse(unit.publishDue(NOW));
        assertEquals(NovelPublicationStatus.SCHEDULED, unit.getStatus());

        assertTrue(unit.publishDue(TOMORROW));
        novelUnitRepository.save(unit);
        assertEquals(NovelPublicationStatus.PUBLISHED, unit.getStatus());
        assertEquals(TOMORROW, unit.getPublishedAt());
        assertEquals(TOMORROW, unit.getScheduledAt());
    }

    @Test
    @DisplayName("예약이 취소됐거나 이미 공개한 회차는 예약했던 시각이 남아 있어도 건너뛴다")
    void skipsUnitsNotScheduled() {
        assertFalse(unit.publishDue(NOW));

        unit.schedule(firstVersion, TOMORROW, NOW);
        unit.unschedule();
        assertFalse(unit.publishDue(NEXT_WEEK));
        assertEquals(NovelPublicationStatus.DRAFT, unit.getStatus());

        unit.publish(firstVersion, NOW);
        assertFalse(unit.publishDue(NEXT_WEEK));
        assertEquals(NOW, unit.getPublishedAt());
    }

    // ---- 내리기

    @Test
    @DisplayName("공개한 회차를 내리면 팔지 않는다")
    void hidesPublishedUnit() {
        unit.publish(firstVersion, NOW);
        unit.hide();
        novelUnitRepository.save(unit);

        assertEquals(NovelPublicationStatus.HIDDEN, unit.getStatus());
        assertEquals(NOW, unit.getPublishedAt());
        assertFalse(unit.isRentable(series.getSeasons().get(0)));
    }

    @Test
    @DisplayName("작성 중이거나 예약했거나 이미 내린 회차는 내릴 수 없다")
    void rejectsHidingOthers() {
        BusinessException draft = assertThrows(BusinessException.class, () -> unit.hide());
        unit.schedule(firstVersion, TOMORROW, NOW);
        BusinessException scheduled = assertThrows(BusinessException.class, () -> unit.hide());
        unit.publish(firstVersion, NOW);
        unit.hide();
        BusinessException hidden = assertThrows(BusinessException.class, () -> unit.hide());

        assertEquals(NovelErrorCode.UNIT_NOT_PUBLISHED, draft.getErrorCode());
        assertEquals(NovelErrorCode.UNIT_NOT_PUBLISHED, scheduled.getErrorCode());
        assertEquals(NovelErrorCode.UNIT_NOT_PUBLISHED, hidden.getErrorCode());
    }

    // ---- 관리자가 중단한 회차. 중단하는 기능이 아직 없어서 SQL로 바꾼다

    @Test
    @DisplayName("관리자가 중단한 회차는 작가가 공개, 예약, 내리기를 할 수 없다")
    void rejectsEverythingForTakenDownUnit() {
        unit.publish(firstVersion, NOW);
        novelUnitRepository.save(unit);
        jdbcTemplate.update("update novel_unit set status = 'TAKEN_DOWN' where id = ?", unit.getId());
        entityManager.refresh(unit);

        BusinessException publish = assertThrows(BusinessException.class, () -> unit.publish(secondVersion, TOMORROW));
        BusinessException schedule = assertThrows(BusinessException.class, () -> unit.schedule(secondVersion, NEXT_WEEK, TOMORROW));
        BusinessException unschedule = assertThrows(BusinessException.class, () -> unit.unschedule());
        BusinessException hide = assertThrows(BusinessException.class, () -> unit.hide());

        assertEquals(NovelErrorCode.UNIT_NOT_PUBLISHABLE, publish.getErrorCode());
        assertEquals(NovelErrorCode.UNIT_NOT_PUBLISHABLE, schedule.getErrorCode());
        assertEquals(NovelErrorCode.UNIT_NOT_SCHEDULED, unschedule.getErrorCode());
        assertEquals(NovelErrorCode.UNIT_NOT_PUBLISHED, hide.getErrorCode());
        assertFalse(unit.publishDue(NEXT_WEEK));
    }

    // ---- 겹친 요청

    @Test
    @DisplayName("같은 시즌에 같은 번호의 회차를 저장하면 UNIT_NUMBER_CONFLICT다")
    void rejectsSameEpisodeNo() {
        BusinessException e = assertThrows(BusinessException.class, () -> saveUnit(2));

        assertEquals(NovelErrorCode.UNIT_NUMBER_CONFLICT, e.getErrorCode());
    }

    @Test
    @DisplayName("읽은 뒤에 다른 요청이 회차를 고쳤으면 UNIT_EDIT_CONFLICT다")
    void rejectsOverlappingEdit() {
        jdbcTemplate.update("update novel_unit set revision = revision + 1 where id = ?", unit.getId());

        unit.rename("두 번째 손님");
        BusinessException e = assertThrows(BusinessException.class, () -> novelUnitRepository.save(unit));

        assertEquals(NovelErrorCode.UNIT_EDIT_CONFLICT, e.getErrorCode());
    }

    private NovelUnit saveUnit(int episodeNo) {
        NovelUnit saved = NovelUnit.create(series.getSeasons().get(0).getId(), episodeNo, "두 번째 밤", Money.rentalPrice(new BigDecimal("700")));
        novelUnitRepository.save(saved);
        return saved;
    }

    private NovelUnitVersion saveVersion(NovelUnit owner, int versionNo) {
        StoredObject source = StoredObject.of("novel/epub/" + UUID.randomUUID() + ".epub", "a".repeat(64));
        NovelUnitVersion version = NovelUnitVersion.create(owner.getId(), versionNo, new InspectedEpub(source, 2048, "3.0", "1", 5200), AiDisclosure.NOT_DECLARED);
        entityManager.persist(version);
        return version;
    }
}
