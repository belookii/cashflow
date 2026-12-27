#!/usr/bin/env bash
# End-to-end scenario for the CashFlow console application.
# Usage: e2e-cli.sh <docker-image> [report-directory]
set -Eeuo pipefail

IMAGE="${1:?usage: e2e-cli.sh <docker-image> [report-directory]}"
REPORT_DIR="${2:-$(mktemp -d)}"
VOLUME="cashflow-e2e-data"
REPORT_FILE="${REPORT_DIR}/e2e-report.txt"

mkdir -p "${REPORT_DIR}"
: > "${REPORT_FILE}"

log() {
    printf '\n=== %s ===\n' "$*" | tee -a "${REPORT_FILE}"
}

expect() {
    local pattern="$1"
    local haystack="$2"
    if ! grep -qF -- "${pattern}" <<< "${haystack}"; then
        printf 'FAIL: expected fragment not found: %s\n' "${pattern}" | tee -a "${REPORT_FILE}"
        exit 1
    fi
    printf 'OK: %s\n' "${pattern}" | tee -a "${REPORT_FILE}"
}

cleanup() {
    docker volume rm -f "${VOLUME}" >/dev/null 2>&1 || true
}
trap cleanup EXIT

cleanup

log "Scenario 1/4: image starts and reports its version"
VERSION_OUTPUT="$(docker run --rm "${IMAGE}" --version)"
echo "${VERSION_OUTPUT}" | tee -a "${REPORT_FILE}"
expect "cashflow " "${VERSION_OUTPUT}"

log "Scenario 2/4: register, login, record income and expenses, build a report"
FIRST_RUN="$(printf '%s\n' \
    'register e2e_user Str0ng!Pass' \
    'login e2e_user Str0ng!Pass' \
    'category add income Salary' \
    'category add expense Food' \
    'category add expense Transport' \
    'income Salary 63000 2026-11-01' \
    'expense Food 300 2026-11-02' \
    'expense Transport 3000 2026-11-03' \
    'report' \
    'exit' | docker run --rm -i -v "${VOLUME}:/app/data" "${IMAGE}")"
echo "${FIRST_RUN}" | tee -a "${REPORT_FILE}"
expect "Общий доход: 63,000.00" "${FIRST_RUN}"
expect "Общие расходы: 3,300.00" "${FIRST_RUN}"
expect "Баланс: 59,700.00" "${FIRST_RUN}"

log "Scenario 3/4: data survives a container restart (named volume)"
SECOND_RUN="$(printf '%s\n' \
    'login e2e_user Str0ng!Pass' \
    'status' \
    'exit' | docker run --rm -i -v "${VOLUME}:/app/data" "${IMAGE}")"
echo "${SECOND_RUN}" | tee -a "${REPORT_FILE}"
expect "Текущий баланс: 59,700.00" "${SECOND_RUN}"
expect "Операций: 3" "${SECOND_RUN}"

log "Scenario 4/4: export of the wallet to a file inside the volume"
EXPORT_RUN="$(printf '%s\n' \
    'login e2e_user Str0ng!Pass' \
    'export json /app/data/e2e-export.json' \
    'exit' | docker run --rm -i -v "${VOLUME}:/app/data" "${IMAGE}")"
echo "${EXPORT_RUN}" | tee -a "${REPORT_FILE}"
EXPORTED="$(docker run --rm -v "${VOLUME}:/app/data" --entrypoint sh "${IMAGE}" \
    -c 'cat /app/data/e2e-export.json')"
echo "${EXPORTED}" | tee -a "${REPORT_FILE}"
expect "Salary" "${EXPORTED}"
expect "Transport" "${EXPORTED}"

log "E2E scenario passed"
