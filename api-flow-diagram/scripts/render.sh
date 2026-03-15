#!/usr/bin/env bash
# render.sh — Mermaid .mmd 파일을 PNG/SVG 이미지로 렌더링
# 사용법: bash render.sh <input.mmd> <output.png|output.svg>

set -e

INPUT="$1"
OUTPUT="$2"

if [ -z "$INPUT" ] || [ -z "$OUTPUT" ]; then
  echo "사용법: bash render.sh <input.mmd> <output.png>"
  exit 1
fi

if [ ! -f "$INPUT" ]; then
  echo "❌ 입력 파일을 찾을 수 없습니다: $INPUT"
  exit 1
fi

# --- mmdc (Mermaid CLI) 시도 ---
if command -v mmdc &>/dev/null; then
  echo "🔧 mmdc 발견. 렌더링 중..."
  mmdc -i "$INPUT" -o "$OUTPUT" -b white --width 1600
  echo "✅ 저장 완료: $OUTPUT"
  exit 0
fi

# --- npx mmdc 시도 ---
if command -v npx &>/dev/null; then
  echo "🔧 npx로 mmdc 실행 시도..."
  npx --yes @mermaid-js/mermaid-cli mmdc -i "$INPUT" -o "$OUTPUT" -b white --width 1600
  if [ $? -eq 0 ]; then
    echo "✅ 저장 완료: $OUTPUT"
    exit 0
  fi
fi

# --- 폴백 ---
echo ""
echo "⚠️  Mermaid CLI(mmdc)를 찾을 수 없습니다."
echo "   .mmd 파일은 저장되었습니다: $INPUT"
echo ""
echo "이미지로 변환하려면:"
echo "  [방법 1] npm install -g @mermaid-js/mermaid-cli"
echo "           mmdc -i $INPUT -o $OUTPUT -b white --width 1600"
echo "  [방법 2] https://mermaid.live — 내용 붙여넣기"
echo "  [방법 3] VS Code 'Markdown Preview Mermaid Support' 확장"
exit 1
