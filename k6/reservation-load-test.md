# 예약 API 부하 테스트 런북

## 고정 요청률 부하 테스트

`constant-arrival-rate`로 초당 예약 시도 횟수를 고정한다. 각 반복은 준비된 좌석·시간대 조합을 순서대로 선택한다.

1. RATE 50에서 시작한다. 각 실행은 60초이며 `PRE_ALLOCATED_VUS`와 `MAX_VUS`는 모두 500으로 고정한다. 매 실행 전 원격 DB를 초기화한다.
2. 누락이 0건이고 모든 threshold를 통과하면 RATE를 두 배로 올린다.
3. 첫 실패 RATE와 마지막 통과 RATE 사이를 정수 단위로 이진 탐색한다. 두 값의 차이가 1이면 통과 RATE를 기록한다.

실제 요청률, p95, 예약 성공·충돌·기타 실패 건수, 누락 건수와 threshold 결과를 기록한다. p95는 통과 조건에 포함하지 않는다.

## 80:20 고정 요청률 부하 테스트

`scripts/reservation-80-20.js`는 `START_DATE`부터 7일간의 슬롯을 사용한다. 슬롯은 좌석·날짜·시간대 조합이다. 데이터 순서에서 앞쪽 약 20%를 인기 슬롯으로 고정하고, 매 5회 중 4회는 인기 슬롯에서, 1회는 나머지 슬롯에서 무작위로 고른다. 비교할 실행에는 같은 데이터 파일과 시작 날짜를 사용한다.

매 실행 전에 테스트 DB의 예약 데이터를 초기화한다. 실행 중에는 예약이 쌓이며, `201`은 성공, `409`는 좌석 충돌로 각각 집계한다. 그 외 응답이나 누락된 반복이 있으면 테스트가 실패한다.

## 결과 파일

앱의 배포 커밋별로 터미널 출력을 모은다. 원격 이미지가 현재 `HEAD`로 빌드됐다면 `git rev-parse --short HEAD`로 해시를 확인한다.

```text
result/<배포-커밋-해시>/reservation/constant-arrival-rate-sequential-seats-<RATE>-<UTC 시작 시각>-<duration>.log
result/abc1234/reservation/constant-arrival-rate-sequential-seats-50-20261206T194706Z-60s.log
```

`sequential-seats`는 좌석 선택 방식이고, `60s`는 설정한 부하 주입 시간이다. 각 로그에는 k6 시작·종료 UTC 시각과 종료 코드를 함께 남긴다.

## 실행 예시

아래 명령을 k6 디렉토리에서 실행한다. 동일한 시나리오에서 요청률을 바꿀 때는 두 번째 인자만 바꾼다.

```zsh
run_reservation_test() {
  setopt localoptions pipefail
  local commit=$1 rate=$2 distribution=${3:-sequential} duration=60
  local selection="${distribution}-seats"
  local dir="result/${commit}/reservation"
  local script started_at log exit_code=0

  case "$distribution" in
    sequential) script=scripts/reservation-throughput.js ;;
    80-20) script=scripts/reservation-80-20.js ;;
    *) return 2 ;;
  esac

  mkdir -p "$dir" || return
  ssh mercury './lilserve/k6/scripts/reset-reservations.sh lilserve' || return

  started_at=$(date -u +%Y%m%dT%H%M%SZ)
  log="$dir/constant-arrival-rate-${selection}-${rate}-${started_at}-${duration}s.log"
  {
    printf 'started_at=%s\n' "$started_at"
    k6 run --quiet -e BASE_URL=http://mercury.tail8e0236.ts.net:8080 \
      -e DATA_FILE=../data/export.json -e START_DATE=2026-01-01 \
      -e DURATION="${duration}s" -e RATE="$rate" \
      -e PRE_ALLOCATED_VUS=500 -e MAX_VUS=500 \
      "$script" || exit_code=$?
    printf 'finished_at=%s\nexit_code=%s\n' "$(date -u +%Y%m%dT%H%M%SZ)" "$exit_code"
    exit "$exit_code"
  } 2>&1 | tee "$log"
}

run_reservation_test '<배포-커밋-해시>' 50
run_reservation_test '<배포-커밋-해시>' 50 80-20
```
