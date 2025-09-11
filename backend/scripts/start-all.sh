#!/bin/bash

# 🚀 폐기물 관리 시스템 전체 실행 스크립트
# 서버와 AI를 한 번에 실행합니다

echo "🚀 폐기물 관리 시스템 시작 중..."
echo "=================================="

# 색상 정의
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# 함수: 에러 처리
handle_error() {
    echo -e "${RED}❌ 오류 발생: $1${NC}"
    echo -e "${YELLOW}💡 해결 방법을 확인해주세요.${NC}"
    exit 1
}

# 함수: 성공 메시지
success_msg() {
    echo -e "${GREEN}✅ $1${NC}"
}

# 함수: 정보 메시지
info_msg() {
    echo -e "${BLUE}ℹ️  $1${NC}"
}

# 함수: 경고 메시지
warn_msg() {
    echo -e "${YELLOW}⚠️  $1${NC}"
}

# 1. 필수 파일 확인
echo "📋 필수 파일 확인 중..."

# Node.js 확인
if ! command -v node &> /dev/null; then
    handle_error "Node.js가 설치되지 않았습니다. Node.js를 설치해주세요."
fi

# Python 확인
if ! command -v python3 &> /dev/null; then
    handle_error "Python3가 설치되지 않았습니다. Python3를 설치해주세요."
fi

# 필수 파일들 확인
required_files=(
    "server.js"
    "package.json"
    "ai/ai-server-pytorch.py"
    "ai/requirements-ai.txt"
    "ai/ai-config.json"
)

for file in "${required_files[@]}"; do
    if [ ! -f "$file" ]; then
        handle_error "필수 파일이 없습니다: $file"
    fi
done

success_msg "모든 필수 파일이 확인되었습니다."

# 2. AI 모델 파일 확인
echo "🤖 AI 모델 파일 확인 중..."
if [ ! -f "ai/best.pt" ]; then
    warn_msg "AI 모델 파일(ai/best.pt)이 없습니다."
    echo "AI 분석 기능은 사용할 수 없지만 서버는 실행됩니다."
    AI_AVAILABLE=false
else
    success_msg "AI 모델 파일이 확인되었습니다."
    AI_AVAILABLE=true
fi

# 3. Node.js 의존성 확인
echo "📦 Node.js 의존성 확인 중..."
if [ ! -d "node_modules" ]; then
    warn_msg "node_modules 폴더가 없습니다."
    if command -v npm &> /dev/null; then
        info_msg "npm을 사용하여 의존성을 설치합니다..."
        npm install || handle_error "npm install 실패"
    else
        warn_msg "npm이 없습니다. 수동으로 의존성을 설치해주세요."
        echo "필요한 패키지: express, cors, body-parser, multer, mysql2, axios, dotenv, bcrypt"
    fi
else
    success_msg "Node.js 의존성이 확인되었습니다."
fi

# 4. Python 가상환경 설정
echo "🐍 Python 환경 설정 중..."
if [ ! -d "ai_env" ]; then
    info_msg "Python 가상환경을 생성합니다..."
    python3 -m venv ai_env || handle_error "가상환경 생성 실패"
fi

# 가상환경 활성화
source ai_env/bin/activate || handle_error "가상환경 활성화 실패"

# Python 의존성 설치
if [ "$AI_AVAILABLE" = true ]; then
    info_msg "Python 의존성을 설치합니다..."
    pip install -r ai/requirements-ai.txt || handle_error "Python 의존성 설치 실패"
fi

success_msg "Python 환경이 준비되었습니다."

# 5. 포트 확인
echo "🔌 포트 확인 중..."
BACKEND_PORT=3000
AI_PORT=8000

# 포트 사용 중인지 확인
check_port() {
    if lsof -Pi :$1 -sTCP:LISTEN -t >/dev/null 2>&1; then
        return 0  # 포트 사용 중
    else
        return 1  # 포트 사용 안함
    fi
}

if check_port $BACKEND_PORT; then
    warn_msg "포트 $BACKEND_PORT가 이미 사용 중입니다."
    echo "기존 프로세스를 종료하거나 다른 포트를 사용해주세요."
fi

if check_port $AI_PORT; then
    warn_msg "포트 $AI_PORT가 이미 사용 중입니다."
    echo "기존 프로세스를 종료하거나 다른 포트를 사용해주세요."
fi

# 6. 환경변수 파일 확인
echo "⚙️  환경변수 확인 중..."
if [ ! -f ".env" ]; then
    warn_msg ".env 파일이 없습니다."
    echo "기본 설정으로 실행됩니다."
    echo "데이터베이스 연결에 문제가 있을 수 있습니다."
fi

# 7. 프로세스 정리 함수
cleanup() {
    echo ""
    echo "🛑 서버 종료 중..."
    
    # 백그라운드 프로세스들 종료
    if [ ! -z "$BACKEND_PID" ]; then
        kill $BACKEND_PID 2>/dev/null
        echo "백엔드 서버 종료됨"
    fi
    
    if [ ! -z "$AI_PID" ]; then
        kill $AI_PID 2>/dev/null
        echo "AI 서버 종료됨"
    fi
    
    # 가상환경 비활성화
    deactivate 2>/dev/null
    
    echo "✅ 모든 서버가 종료되었습니다."
    exit 0
}

# 시그널 핸들러 설정
trap cleanup SIGINT SIGTERM

# 8. 서버 실행
echo ""
echo "🚀 서버들을 시작합니다..."
echo "=================================="

# AI 서버 시작 (모델이 있는 경우에만)
if [ "$AI_AVAILABLE" = true ]; then
    echo "🤖 AI 서버 시작 중... (포트: $AI_PORT)"
    cd ai
    python ai-server-pytorch.py &
    AI_PID=$!
    cd ..
    
    # AI 서버 시작 대기
    sleep 3
    
    # AI 서버 상태 확인
    if kill -0 $AI_PID 2>/dev/null; then
        success_msg "AI 서버가 시작되었습니다. (PID: $AI_PID)"
    else
        warn_msg "AI 서버 시작에 실패했습니다."
        AI_PID=""
    fi
else
    echo "⚠️  AI 모델이 없어서 AI 서버를 건너뜁니다."
    AI_PID=""
fi

# 백엔드 서버 시작
echo "🌐 백엔드 서버 시작 중... (포트: $BACKEND_PORT)"
node server.js &
BACKEND_PID=$!

# 백엔드 서버 시작 대기
sleep 2

# 백엔드 서버 상태 확인
if kill -0 $BACKEND_PID 2>/dev/null; then
    success_msg "백엔드 서버가 시작되었습니다. (PID: $BACKEND_PID)"
else
    handle_error "백엔드 서버 시작에 실패했습니다."
fi

# 9. 서버 상태 확인
echo ""
echo "📊 서버 상태 확인 중..."
sleep 2

# 백엔드 서버 연결 테스트
if curl -s http://localhost:$BACKEND_PORT > /dev/null 2>&1; then
    success_msg "백엔드 서버 연결 성공"
else
    warn_msg "백엔드 서버 연결 실패"
fi

# AI 서버 연결 테스트 (AI가 실행 중인 경우)
if [ ! -z "$AI_PID" ]; then
    if curl -s http://localhost:$AI_PORT/health > /dev/null 2>&1; then
        success_msg "AI 서버 연결 성공"
    else
        warn_msg "AI 서버 연결 실패"
    fi
fi

# 10. 실행 정보 출력
echo ""
echo "🎉 서버들이 성공적으로 시작되었습니다!"
echo "=================================="
echo -e "${GREEN}🌐 백엔드 서버: http://localhost:$BACKEND_PORT${NC}"
if [ ! -z "$AI_PID" ]; then
    echo -e "${GREEN}🤖 AI 서버: http://localhost:$AI_PORT${NC}"
fi
echo ""
echo "📋 실행 중인 프로세스:"
echo "  - 백엔드 서버 PID: $BACKEND_PID"
if [ ! -z "$AI_PID" ]; then
    echo "  - AI 서버 PID: $AI_PID"
fi
echo ""
echo "🛑 종료하려면 Ctrl+C를 누르세요"
echo "=================================="

# 11. 로그 모니터링
echo "📝 서버 로그를 모니터링합니다..."
echo ""

# 프로세스들이 살아있는지 주기적으로 확인
while true; do
    sleep 5
    
    # 백엔드 서버 상태 확인
    if ! kill -0 $BACKEND_PID 2>/dev/null; then
        echo -e "${RED}❌ 백엔드 서버가 예기치 않게 종료되었습니다.${NC}"
        cleanup
    fi
    
    # AI 서버 상태 확인 (AI가 실행 중인 경우)
    if [ ! -z "$AI_PID" ] && ! kill -0 $AI_PID 2>/dev/null; then
        echo -e "${YELLOW}⚠️  AI 서버가 예기치 않게 종료되었습니다.${NC}"
        AI_PID=""
    fi
done
