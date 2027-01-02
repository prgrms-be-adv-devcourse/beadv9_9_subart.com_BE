#!/usr/bin/env bash
# 샘플 EPUB을 content-service가 원고를 읽는 로컬 폴더에 넣는다. 원고를 올리는 API가 생기기 전까지 본문 읽기를 시험할 때 쓴다.
# docker/postgres/sample/novel-units.sql의 회차 9001~9006이 가리키는 파일 키(novel/epub/sample-<회차>.epub)로 복사한다.
# 여러 번 실행해도 같은 상태가 된다. 저장소의 어느 폴더에서 실행해도 된다.
#   bash docker/novel/sample/copy-sample-epub.sh
#
# 폴더는 config-repo/content-service.yml의 content.novel.storage.local-dir과 같아야 한다.
# 기본값은 저장소 안의 local-storage/novel-files이고(git에는 올리지 않는다), 환경 변수 NOVEL_STORAGE_DIR로 바꾼다.
set -euo pipefail

here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
root="$(cd "$here/../../.." && pwd)"
dir="${NOVEL_STORAGE_DIR:-local-storage/novel-files}"
case "$dir" in
    /*) ;;                      # 절대 경로는 그대로 쓴다
    *) dir="$root/$dir" ;;      # 상대 경로는 저장소의 뿌리에서 시작한다. content-service도 그렇게 읽는다
esac
target="$dir/novel/epub"

mkdir -p "$target"
for unit_id in 9001 9002 9003 9004 9005 9006; do
    cp "$here/sample.epub" "$target/sample-$unit_id.epub"
done
echo "샘플 EPUB 6개를 넣었습니다: $target"
