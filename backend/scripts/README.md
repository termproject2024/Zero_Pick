# 🚀 서버 실행 스크립트 가이드

이 폴더에는 폐기물 관리 시스템의 서버들을 실행하는 스크립트들이 있습니다.

## 📋 스크립트 목록

### 🎯 `start-all.sh` / `start-all.bat`
**한 번에 모든 서버 실행 (권장)**

- 백엔드 서버 (Node.js) + AI 서버 (Python)를 동시에 실행
- 자동으로 의존성 확인 및 설치
- 포트 충돌 검사
- 서버 상태 모니터링
- 깔끔한 종료 처리

**사용법:**
```bash
# Linux/Mac
./scripts/start-all.sh
# 또는
npm run start:all

# Windows
scripts\start-all.bat
# 또는
npm run start:all:win
```

### 🤖 `start-ai-server.sh` / `start-ai-server.bat`
**AI 서버만 실행**

- Python 가상환경 설정
- AI 모델 로드 및 서버 실행
- PyTorch 모델 (`best.pt`) 사용

**사용법:**
```bash
# Linux/Mac
./scripts/start-ai-server.sh

# Windows
scripts\start-ai-server.bat
```

## 🔧 스크립트 기능

### ✅ 자동 확인 사항
- Node.js 설치 여부
- Python 설치 여부
- 필수 파일 존재 여부
- AI 모델 파일 (`ai/best.pt`) 존재 여부
- 포트 사용 중 여부
- 환경변수 파일 (`.env`) 존재 여부

### 🛠️ 자동 설치
- Node.js 의존성 (`npm install`)
- Python 가상환경 생성
- Python 의존성 설치

### 📊 모니터링
- 서버 상태 실시간 확인
- 연결 테스트
- 프로세스 상태 모니터링

### 🛑 안전한 종료
- Ctrl+C로 모든 서버 동시 종료
- 백그라운드 프로세스 정리
- 가상환경 비활성화

## 🚨 문제 해결

### npm이 없는 경우
스크립트는 npm 없이도 실행됩니다:
- Node.js 의존성을 수동으로 설치하라는 안내 메시지 표시
- 필요한 패키지 목록 제공

### AI 모델이 없는 경우
- AI 서버는 건너뛰고 백엔드 서버만 실행
- 경고 메시지 표시

### 포트가 사용 중인 경우
- 경고 메시지 표시
- 기존 프로세스 종료 안내

## 📝 로그 확인

### Linux/Mac
```bash
# 실행 중인 프로세스 확인
ps aux | grep -E "(node|python)"

# 포트 사용 확인
lsof -i :3000  # 백엔드 서버
lsof -i :8000  # AI 서버
```

### Windows
```cmd
# 실행 중인 프로세스 확인
tasklist | findstr -E "(node|python)"

# 포트 사용 확인
netstat -an | findstr ":3000"  # 백엔드 서버
netstat -an | findstr ":8000"  # AI 서버
```

## 🎯 권장 사용법

1. **개발 시**: `start-all.sh` 사용 (모든 서버 한 번에 실행)
2. **AI만 테스트**: `start-ai-server.sh` 사용
3. **백엔드만 테스트**: `npm start` 사용

## 🔗 관련 링크

- [메인 README](../README.md)
- [AI 연동 가이드](../ai/README.md)
