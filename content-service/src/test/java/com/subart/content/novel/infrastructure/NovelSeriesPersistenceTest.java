package com.subart.content.novel.infrastructure;

import com.subart.common.error.BusinessException;
import com.subart.content.common.domain.StoredObject;
import com.subart.content.novel.domain.NovelErrorCode;
import com.subart.content.novel.domain.NovelSerializationStatus;
import com.subart.content.novel.domain.NovelSeries;
import com.subart.content.novel.domain.NovelSeriesDetails;
import com.subart.content.novel.domain.NovelSeriesRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// 시리즈를 실제 DB에 저장하고 다시 읽는다. 두 요청이 같은 작품을 겹쳐 고치는 경우도 본다.
// Docker가 떠 있어야 한다. 겹친 요청은 커밋해야 볼 수 있어서 되돌리지 않는다. 대신 테스트마다 새 시리즈를 쓴다.
@Testcontainers
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class NovelSeriesPersistenceTest {

    // 목 데이터: 창작자 7의 작품. 장르 1과 태그 1, 2는 마이그레이션이 처음 넣는 것이다
    private static final Long CREATOR = 7L;
    private static final NovelSeriesDetails DETAILS =
        new NovelSeriesDetails("달빛 여관", "산속 여관의 이야기", 1L, NovelSerializationStatus.ONGOING, false);

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private NovelSeriesRepository novelSeriesRepository;

    @Autowired
    private TransactionTemplate transaction;

    private Long seriesId;
    private Long firstSeasonId;

    @BeforeEach
    void createSeries() {
        NovelSeries series = NovelSeries.create(CREATOR, DETAILS, List.of(1L, 2L));
        transaction.executeWithoutResult(status -> novelSeriesRepository.save(series));
        seriesId = series.getId();
        firstSeasonId = series.getSeasons().get(0).getId();
    }

    // ---- 저장하고 다시 읽기

    @Test
    @DisplayName("만든 작품을 다시 읽으면 시즌 1과 태그까지 그대로 나온다")
    void readsCreatedSeries() {
        transaction.executeWithoutResult(status -> {
            NovelSeries found = novelSeriesRepository.findById(seriesId).orElseThrow();

            assertEquals("달빛 여관", found.getTitle());
            assertEquals(Set.of(1L, 2L), found.getTagIds());
            assertEquals(1, found.getSeasons().size());
            assertEquals(1, found.getSeasons().get(0).getFreeThroughEpisodeNo());
            assertEquals(0, found.getRevision());
        });
    }

    @Test
    @DisplayName("태그가 없는 작품도 저장할 수 있다")
    void savesSeriesWithoutTags() {
        NovelSeries series = NovelSeries.create(CREATOR, DETAILS, List.of());
        transaction.executeWithoutResult(status -> novelSeriesRepository.save(series));

        transaction.executeWithoutResult(status ->
            assertTrue(novelSeriesRepository.findById(series.getId()).orElseThrow().getTagIds().isEmpty()));
    }

    @Test
    @DisplayName("표지의 파일 키와 해시를 저장한다")
    void savesCover() {
        change(series -> series.changeCover(StoredObject.of("novel/cover/1.png", "a".repeat(64))));

        assertEquals("novel/cover/1.png", novelSeriesRepository.findById(seriesId).orElseThrow().getCover().getObjectKey());
    }

    // ---- revision. 무엇을 고쳐도 1씩 오른다. 저장한 직후의 객체에도 새 번호가 있어야 응답에 담을 수 있다

    @Test
    @DisplayName("시즌의 무료 범위만 바꿔도 작품의 revision이 오른다")
    void raisesRevisionWhenFreeRangeChanges() {
        long revision = change(series -> series.changeFreeThroughEpisodeNo(firstSeasonId, 3));

        assertEquals(1, revision);
        assertEquals(1, revisionInDatabase());
    }

    @Test
    @DisplayName("시즌의 이름만 바꿔도 작품의 revision이 오른다")
    void raisesRevisionWhenSeasonIsRenamed() {
        long revision = change(series -> series.renameSeason(firstSeasonId, "봄 손님"));

        assertEquals(1, revision);
        assertEquals(1, revisionInDatabase());
    }

    @Test
    @DisplayName("시즌을 더하면 작품의 revision이 오른다")
    void raisesRevisionWhenSeasonIsAdded() {
        long revision = change(series -> series.addSeason("겨울 손님"));

        assertEquals(1, revision);
        assertEquals(1, revisionInDatabase());
    }

    @Test
    @DisplayName("태그만 바꿔도 작품의 revision이 오른다")
    void raisesRevisionWhenTagsChange() {
        long revision = change(series -> series.changeTags(List.of(2L, 3L)));

        assertEquals(1, revision);
        assertEquals(1, revisionInDatabase());
    }

    // ---- 겹친 수정. 바깥 트랜잭션이 작품을 읽은 뒤에 다른 요청이 먼저 고치고 커밋한다

    @Test
    @DisplayName("두 요청이 무료 범위를 겹쳐 바꾸면 늦은 쪽이 SERIES_EDIT_CONFLICT다")
    void rejectsOverlappingFreeRangeChange() {
        BusinessException e = assertThrows(BusinessException.class, () -> transaction.executeWithoutResult(status -> {
            NovelSeries mine = novelSeriesRepository.findById(seriesId).orElseThrow();
            changeInOtherRequest(series -> series.changeFreeThroughEpisodeNo(firstSeasonId, 3));

            mine.changeFreeThroughEpisodeNo(mine.getSeasons().get(0).getId(), 5);
            novelSeriesRepository.save(mine);
        }));

        assertEquals(NovelErrorCode.SERIES_EDIT_CONFLICT, e.getErrorCode());
        transaction.executeWithoutResult(status ->
            assertEquals(3, novelSeriesRepository.findById(seriesId).orElseThrow().getSeasons().get(0).getFreeThroughEpisodeNo()));
    }

    @Test
    @DisplayName("두 요청이 시즌을 겹쳐 더하면 늦은 쪽이 SERIES_EDIT_CONFLICT이고 시즌 2는 하나다")
    void rejectsOverlappingSeasonAddition() {
        BusinessException e = assertThrows(BusinessException.class, () -> transaction.executeWithoutResult(status -> {
            NovelSeries mine = novelSeriesRepository.findById(seriesId).orElseThrow();
            mine.addSeason("내 시즌");
            changeInOtherRequest(series -> series.addSeason("먼저 저장한 시즌"));

            novelSeriesRepository.save(mine);
        }));

        assertEquals(NovelErrorCode.SERIES_EDIT_CONFLICT, e.getErrorCode());
        transaction.executeWithoutResult(status -> {
            NovelSeries found = novelSeriesRepository.findById(seriesId).orElseThrow();
            assertEquals(2, found.getSeasons().size());
            assertEquals("먼저 저장한 시즌", found.getSeasons().get(1).getTitle());
        });
    }

    // 한 요청처럼 읽고, 고치고, 저장한다. 저장한 직후 객체의 revision을 돌려준다.
    private long change(Consumer<NovelSeries> change) {
        return transaction.execute(status -> {
            NovelSeries series = novelSeriesRepository.findById(seriesId).orElseThrow();
            change.accept(series);
            novelSeriesRepository.save(series);
            return series.getRevision();
        });
    }

    // 다른 스레드에서 고치고 커밋한 뒤 돌아온다. 스레드가 다르면 트랜잭션도 다르다.
    private void changeInOtherRequest(Consumer<NovelSeries> change) {
        CompletableFuture.runAsync(() -> change(change)).join();
    }

    private long revisionInDatabase() {
        return novelSeriesRepository.findById(seriesId).orElseThrow().getRevision();
    }
}
