package com.subart.content.common.domain;

import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

// 식별자를 만들 때 직접 넣는 엔터티의 공통 부모. 저장소로 직접 저장하는 엔터티가 상속한다.
// Spring Data의 save()는 식별자가 있으면 이미 저장된 객체로 보고 merge를 부른다.
// 그러면 SELECT가 한 번 더 나가고 넘긴 객체가 아닌 복사본이 관리된다.
// isNew()로 저장된 적이 있는지를 직접 알려 주면 새 객체는 persist로 간다.
@MappedSuperclass
public abstract class AssignedIdEntity<ID> implements Persistable<ID> {

    @Transient
    private boolean persisted;              // INSERT가 나갔거나 DB에서 읽어 온 객체면 true

    @Override
    public boolean isNew() {
        return !persisted;
    }

    @PostPersist
    @PostLoad
    void markPersisted() {
        this.persisted = true;
    }
}
