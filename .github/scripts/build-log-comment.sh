#!/usr/bin/env bash
# Rút gọn nhật ký build (build.log) thành nội dung bình luận dễ đọc trên điện thoại.
# Cách dùng:  .github/scripts/build-log-comment.sh build.log > comment.md
set -u

LOG="${1:-build.log}"
MARKER="<!-- andrpg-build-log -->"
RUN_ID="${GITHUB_RUN_ID:-?}"

echo "$MARKER"
echo "### ❌ Build lỗi (lần chạy $RUN_ID)"
echo

if [ ! -f "$LOG" ]; then
  echo "Không tìm thấy nhật ký build. Hãy xem chi tiết trong mục Actions."
  exit 0
fi

# In một mục nếu có nội dung. $1 = tiêu đề, các tham số còn lại = lệnh lấy nội dung.
section() {
  local title="$1"
  shift
  local body
  body="$("$@" 2>/dev/null | head -40 | cut -c1-300)"
  if [ -n "$body" ]; then
    echo "<details><summary>$title</summary>"
    echo
    echo '```text'
    echo "$body"
    echo '```'
    echo "</details>"
    echo
  fi
}

section "Lỗi biên dịch" grep -E "^e: |error: " "$LOG"
section "Nguyên nhân" sed -n '/What went wrong/,/^\* Try:/p' "$LOG"
section "Test thất bại" grep -E "FAILED|tests completed|AssertionError|Exception" "$LOG"
section "40 dòng cuối" tail -n 40 "$LOG"
