/**
 * domain 계층 — 엔터티·VO, 업무 규칙·불변 조건·상태 전이.
 *
 * <p>HTTP 요청 객체, ORM 저장 세부, OAuth·PG·메일 SDK에 종속되지 않는다.
 *
 * <p>책임: 감상 세션·이벤트, 이어보기 위치, 책갈피.
 *
 * <p>ERD v1.16 설계 영역: 감상 기록(04).
 *
 * <p>소유 테이블: consumption_session, consumption_event, consumption_progress, bookmark
 *
 * <p>정하지 않은 것: 원고가 새 버전으로 바뀐 뒤 책갈피의 위치를 맞추는 방법. 책갈피를 개발하기 전에 담당자에게
 * 물어 정한다. 책갈피는 회차 버전과 그 안의 위치를 가리키므로, 버전이 바뀌면 같은 위치에 다른 문장이 있을 수 있다.
 * 제안은 책갈피를 만들 때 그 자리의 짧은 문장을 함께 저장하고, 새 버전에서 그 문장을 찾아 여는 것이다. 찾지 못하면
 * 가까운 위치를 열고 원고가 바뀌었다고 알린다. 그러려면 bookmark에 문장을 저장할 컬럼이 필요하다.
 */
package com.subart.consumption.domain;
