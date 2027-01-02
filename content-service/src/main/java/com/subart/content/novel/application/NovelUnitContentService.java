package com.subart.content.novel.application;

import com.subart.common.error.BusinessException;
import com.subart.common.error.CommonErrorCode;
import com.subart.content.novel.application.view.NovelUnitContentView;
import com.subart.content.novel.domain.NovelErrorCode;
import com.subart.content.novel.domain.NovelReadingEligibility;
import com.subart.content.novel.domain.NovelReadingEligibilityRepository;
import com.subart.content.novel.domain.NovelUnit;
import com.subart.content.novel.domain.NovelUnitRepository;
import com.subart.content.novel.domain.NovelUnitVersion;
import com.subart.content.novel.domain.NovelUnitVersionRepository;
import com.subart.content.novel.domain.NovelUnitWithSeason;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

// 독자에게 회차의 본문을 보낸다. 보내도 되는지는 회차의 상태와 열람 자격을 함께 보고 정한다(BR-N19).
// 상태를 읽는 판단은 엔터티가 하고(NovelUnit.isReadable, NovelSeason.isFree, NovelReadingEligibility.isReadableAt),
// 여기서는 묻는 순서만 정한다.
@Service
@RequiredArgsConstructor
public class NovelUnitContentService {

    private final NovelUnitRepository novelUnitRepository;
    private final NovelUnitVersionRepository novelUnitVersionRepository;
    private final NovelReadingEligibilityRepository novelReadingEligibilityRepository;
    private final NovelFileStorage novelFileStorage;

    // 공개된 버전의 EPUB을 돌려준다. memberId는 요청한 회원이고, 로그인하지 않았으면 null이다.
    //
    // 묻는 순서
    //   1. 공개된 회차인가. 아니면 UNIT_NOT_FOUND. 내린 회차는 대여 기간이 남은 회원에게도 보내지 않는다(ND-09)
    //   2. 무료 회차인가. 그러면 로그인과 대여를 묻지 않고 보낸다
    //   3. 로그인했는가. 아니면 LOGIN_REQUIRED
    //   4. 지금 유효한 대여가 있는가. 없으면 RENTAL_REQUIRED, 아직 시작 전이면 RENTAL_NOT_STARTED,
    //      대여 기간이 끝났으면 RENTAL_EXPIRED, 환불을 처리하느라 멈췄으면 RENTAL_SUSPENDED
    //
    // 대여한 회원에게 처음 보내는 것이면 그 시각을 적는다(BR-N31). 이 메서드가 끝나며 커밋한 뒤에 컨트롤러가 파일을 보내므로,
    // 본문이 나갔는데 기록이 없는 일은 없다. 반대로 기록한 뒤 전송이 끊기는 일은 있을 수 있다.
    @Transactional
    public NovelUnitContentView read(Long unitId, Long memberId) {
        NovelUnitWithSeason found = novelUnitRepository.findAllWithSeason(List.of(unitId)).stream()
            .filter(candidate -> candidate.unit().isReadable())
            .findFirst()
            .orElseThrow(() -> new BusinessException(NovelErrorCode.UNIT_NOT_FOUND));
        NovelUnit unit = found.unit();
        Instant now = Instant.now();

        NovelReadingEligibility eligibility = null;     // 무료 회차는 자격 없이 읽는다
        if (!found.season().isFree(unit.getEpisodeNo())) {
            eligibility = findReadableEligibility(memberId, unitId, now);
        }

        // 파일을 먼저 찾는다. 파일이 없어 보내지 못하는 요청에 처음 보낸 시각을 적지 않는다.
        NovelUnitVersion version = novelUnitVersionRepository.findById(unit.getPublishedVersionId())
            .orElseThrow(() -> new IllegalStateException("공개된 회차에 공개 버전이 없음: " + unitId));
        Resource file = novelFileStorage.load(version.getSource().getObjectKey());

        if (eligibility != null) {
            eligibility.recordDelivery(now);
        }
        return new NovelUnitContentView(version.getId(), file);
    }

    // 이 회원이 이 회차를 지금 읽을 수 있는 자격을 찾는다.
    // 이미 본문을 보낸 적이 있는 자격이면 더 적을 것이 없으므로 잠그지 않는다.
    // 처음 보내는 자격이면 행을 잠그고, 잠근 뒤의 상태로 다시 판단한다. 기다리는 사이에 다른 요청이 먼저 보냈거나 환불하려고 열람을 멈췄을 수 있다.
    private NovelReadingEligibility findReadableEligibility(Long memberId, Long unitId, Instant now) {
        if (memberId == null)
            throw new BusinessException(CommonErrorCode.LOGIN_REQUIRED);

        NovelReadingEligibility readable = pickReadable(novelReadingEligibilityRepository.findAll(memberId, unitId), now);
        if (readable.isDelivered())
            return readable;
        return pickReadable(novelReadingEligibilityRepository.findAllForUpdate(memberId, unitId), now);
    }

    // 같은 회차를 다시 대여한 회원은 자격이 여러 개다. 그 가운데 하나라도 지금 읽을 수 있으면 된다. 대여 기간이 가장 늦게 끝나는 것을 고른다.
    // 읽을 수 있는 것이 없으면 까닭에 맞는 오류를 던진다. 환불 처리 중, 아직 시작 전, 대여 기간이 끝남, 그 밖(대여한 적 없음, 회수됨)의 차례로 본다.
    private NovelReadingEligibility pickReadable(List<NovelReadingEligibility> eligibilities, Instant now) {
        Optional<NovelReadingEligibility> readable = eligibilities.stream()
            .filter(eligibility -> eligibility.isReadableAt(now))
            .findFirst();
        if (readable.isPresent())
            return readable.get();

        boolean suspended = eligibilities.stream().anyMatch(eligibility -> eligibility.isSuspendedAt(now));
        if (suspended)
            throw new BusinessException(NovelErrorCode.RENTAL_SUSPENDED);
        boolean notStarted = eligibilities.stream().anyMatch(eligibility -> eligibility.isNotStartedAt(now));
        if (notStarted)
            throw new BusinessException(NovelErrorCode.RENTAL_NOT_STARTED);
        boolean expired = eligibilities.stream().anyMatch(eligibility -> eligibility.isExpiredAt(now));
        if (expired)
            throw new BusinessException(NovelErrorCode.RENTAL_EXPIRED);
        throw new BusinessException(NovelErrorCode.RENTAL_REQUIRED);
    }
}
