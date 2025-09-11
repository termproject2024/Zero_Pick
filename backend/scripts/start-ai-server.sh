#!/bin/bash

# PyTorch AI 서버 시작 스크립트

echo "🤖 PyTorch AI 서버 시작 중..."

# 모델 파일 확인
if [ ! -f "ai/best.pt" ]; then
    echo "❌ 모델 파일을 찾을 수 없습니다: ai/best.pt"
    echo "💡 모델 파일을 ai 폴더에 배치해주세요."
    exit 1
fi

# Python 가상환경 확인 및 생성
if [ ! -d "ai_env" ]; then
    echo "📦 Python 가상환경 생성 중..."
    python3 -m venv ai_env
fi

# 가상환경 활성화
echo "🔧 가상환경 활성화 중..."
source ai_env/bin/activate

# 의존성 설치
echo "📚 필요한 패키지 설치 중..."
pip install -r ai/requirements-ai.txt

# AI 서버 실행
echo "🚀 AI 서버 시작..."
cd ai
python ai-server-pytorch.py
