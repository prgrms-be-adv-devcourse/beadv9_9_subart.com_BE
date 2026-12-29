/**
 * domain 계층 — 도메인(music, novel)이 함께 쓰는 엔터티의 부모와 값.
 *
 * <p>음악과 소설이 같은 뜻으로 쓰는 것만 둔다. 한 도메인만 쓰는 것과 도메인마다 규칙이 다른 것은 그 도메인의 패키지에 둔다.
 * 그래서 가격을 나타내는 Money와 Currency는 여기 두지 않는다. 트랙 가격과 회차 대여 가격은 범위가 다르다.
 *
 * <p>지금 있는 것: 식별자를 직접 넣는 엔터티의 부모(AssignedIdEntity), AI 사용 표시(AiDisclosure),
 * 글자 검사(ControlCharacters, VisibleCharacters), 저장소에 둔 파일의 키와 해시(StoredObject).
 *
 * <p>소유 테이블: 없다. 여기의 클래스는 각 도메인의 테이블에 컬럼으로 들어간다.
 */
package com.subart.content.common.domain;
