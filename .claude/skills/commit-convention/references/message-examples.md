# 커밋 메시지 예시와 근거

다음 메시지는 로컬 `[type]` 규칙의 예시다. 실제 커밋에는 현재 diff에서 확인한 사실만 적는다.

```text
[feature] cart: move quantity rules into Cart.addItem

Keep item creation and duplicate-product handling inside Cart so callers
cannot bypass quantity validation. Include the matching regression test and
contract documentation for this behavior.
```

```text
[fix] payment: reject transitions after completion

Prevent PAID and FAILED payments from changing status again. Add a regression
case for the previously accepted transition.
```

```text
[docs] explain Cart.addItem quantity rules
```

```text
[debug] checkout: include request IDs in failure logs
```

`[feature]`에는 같은 기능의 구현·테스트·필수 문서를 넣을 수 있다. `[docs]`는 문서만 바뀐 별도 작업에 쓴다. 운영 장애라고 확인되지 않은 수정에는 `[hot-fix]`를 사용하지 않는다.

## 참고한 대형 저장소

- [Angular의 커밋 메시지 지침](https://github.com/angular/angular/blob/main/contributing-docs/commit-message-guidelines.md): 목적별 타입, 짧은 제목, 이유를 설명하는 본문, 필요한 경우 footer를 둔다. Angular 원본 형식은 `type(scope):`이며, 여기서는 사용자가 지정한 `[type]`으로 바꿨다.
- [VS Code의 commit 스킬](https://github.com/microsoft/vscode/blob/main/src/vs/sessions/skills/commit/SKILL.md): 커밋 전 실제 스테이징된 diff를 검토하고 후크 실패·변경을 확인한다. 이 스킬은 사용자의 파일을 보호하기 위해 전체 자동 스테이징 방식을 채택하지 않았다.
- [Git 커밋 문서](https://git-scm.com/docs/git-commit)와 [pretty formats](https://git-scm.com/docs/pretty-formats): Git은 작성자·커미터와 각 시각을 커밋 메타데이터에 기록한다. `%an`, `%cn`, `%aI`, `%cI`로 이를 확인한다.
