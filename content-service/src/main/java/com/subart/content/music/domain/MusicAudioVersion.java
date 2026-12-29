package com.subart.content.music.domain;

import com.subart.content.common.domain.AssignedIdEntity;
import com.subart.content.common.domain.StoredObject;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(
    columnNames = {"track_id", "version_no"}))
public class MusicAudioVersion extends AssignedIdEntity<UUID> {

    @Id
    private UUID id;                        // CDN 경로에 쓰인다

    @Column(nullable = false)
    private UUID trackId;                   // 소속 트랙. MusicTrack.id

    @Column(nullable = false)
    private int versionNo;                  // 트랙 안의 버전 번호. 1부터 증가

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MusicAudioVersionStatus status;     // 처리 상태

    @Column(nullable = false)
    private String uploadObjectKey;         // 격리 저장소 키. 서버가 만든 경로

    @Column(nullable = false)
    private Instant uploadExpiresAt;        // 업로드 URL 만료

    @Column(nullable = false)
    private long declaredSizeBytes;         // 업로드 전 신고 크기. 실제 크기와 다르면 반려한다

    @Embedded
    @AttributeOverride(name = "objectKey", column = @Column(name = "source_object_key"))
    @AttributeOverride(name = "checksumSha256", column = @Column(name = "source_checksum_sha256", length = 64))
    private StoredObject source;            // 선택. 검증을 통과한 원본(비공개)

    @Embedded
    private AudioSpec spec;                 // 선택. 판별한 형식과 길이. 컬럼은 detected_format 등 5개

    @Embedded
    private LoudnessProfile loudness;       // 선택. 음량 측정값. 컬럼은 integrated_lufs 등 3개

    @Embedded
    private PreviewWindow preview;          // 미리듣기 구간. 컬럼은 preview_start_ms, preview_duration_ms

    @Column
    private String waveformObjectKey;       // 선택. 파형 미리보기 데이터 객체 키

    @Embedded
    private Fingerprint fingerprint;        // 선택. 음향 지문. 컬럼은 fingerprint

    @Column
    private UUID duplicateOfTrackId;        // 선택. 지문이 일치한 다른 소유자의 트랙

    @Enumerated(EnumType.STRING)
    @Column
    private MusicDuplicateReviewStatus duplicateReviewStatus;   // 선택. 중복 의심 검토 상태

    @Column
    private Instant duplicateReviewedAt;    // 선택. 관리자가 검토를 마친 시각

    @Column
    private UUID selfDuplicateOfTrackId;    // 선택. 지문이 일치한 같은 소유자의 다른 트랙

    @Enumerated(EnumType.STRING)
    @Column
    private MusicAudioRejectionReason rejectionReason;  // 선택. 반려 사유

    @Column(nullable = false)
    private short attemptCount;             // 처리 시도 횟수

    @Column(length = 500)
    private String lastError;               // 선택. 마지막 시스템 오류 요약

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;              // 업로드 URL을 발급한 시각

    @Column
    private Instant readyAt;                // READY가 된 시각

    // 재생본. TRANSCODING에서만 추가한다. 음원 버전을 지우면 함께 지워진다
    @OneToMany(mappedBy = "audioVersion", cascade = CascadeType.ALL)
    private List<MusicAudioRendition> renditions = new ArrayList<>();

    // 권리 확인. 추가만 하고 고치지 않는다. 가장 최근 것이 유효하다
    @OneToMany(mappedBy = "audioVersion", cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @OrderBy("declaredAt")
    private List<MusicRightsDeclaration> rightsDeclarations = new ArrayList<>();

    // 재생본과 권리 확인은 읽기 전용으로 내준다. 더하는 것은 음원 버전의 메서드로만 한다.
    // 클래스의 @Getter가 만드는 getter를 대신한다.
    public List<MusicAudioRendition> getRenditions() {
        return Collections.unmodifiableList(renditions);
    }

    public List<MusicRightsDeclaration> getRightsDeclarations() {
        return Collections.unmodifiableList(rightsDeclarations);
    }
}
