package com.subart.content.music.domain;

public enum MusicAudioRejectionReason {
    UNSUPPORTED_FORMAT,         // WAV·FLAC·AIFF·MP3가 아님(매직 바이트 기준)
    CORRUPTED_FILE,             // 디코딩 실패·손상·중간에 잘린 파일
    DURATION_OUT_OF_RANGE,      // 길이가 30초~20분 밖
    FILE_TOO_LARGE,             // 허용 크기(500MB) 또는 신고 크기를 넘음
    UNSUPPORTED_AUDIO_SPEC,     // 샘플레이트·비트 깊이·채널 수가 허용 범위 밖
    PREVIEW_OUT_OF_RANGE,       // 미리듣기 구간이 곡 밖이거나 곡 길이의 절반을 넘음. 길이는 파일을 분석해야 알 수 있다
    UPLOAD_EXPIRED              // 업로드 URL 만료 전에 파일이 도착하지 않음
}
