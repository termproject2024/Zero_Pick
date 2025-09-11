# 🗑️ 폐기물 관리 시스템 백엔드

## 📋 프로젝트 개요
폐기물 관리 시스템의 백엔드 API 서버입니다. 사용자 관리, 폐기물 예약, AI 이미지 분석, 커뮤니티 기능 등을 제공합니다.

## 🚀 빠른 시작

### 1. 의존성 설치
```bash
npm install
```

### 2. 환경변수 설정
`.env` 파일을 생성하고 다음 내용을 추가하세요:
```env
# 데이터베이스 설정
DB_HOST=localhost
DB_USER=your_username
DB_PASSWORD=your_password
DB_NAME=waste_management

# 서버 설정
PORT=3000

# AI 서버 설정
AI_SERVER_URL=http://localhost:8000
```

### 3. 서버 실행

#### 🎯 한 번에 모든 서버 실행 (권장)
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

#### 🔧 백엔드 서버만 실행
```bash
npm start
# 또는
node server.js
```

## 🤖 AI 서버 연동

### AI 서버만 실행
```bash
# Linux/Mac
chmod +x scripts/start-ai-server.sh
./scripts/start-ai-server.sh

# Windows
scripts/start-ai-server.bat
```

자세한 AI 연동 가이드는 [ai/README.md](ai/README.md)를 참고하세요.

## 📁 프로젝트 구조

```
backend/
├── 📁 ai/                    # AI 관련 파일들
│   ├── best.pt              # PyTorch 모델 파일
│   ├── ai-server-pytorch.py # AI 서버
│   ├── ai-server-example.py # AI 서버 예시
│   ├── requirements-ai.txt  # Python 의존성
│   └── ai-config.json       # AI 설정
├── 📁 config/               # 설정 파일들
│   └── db.js               # 데이터베이스 설정
├── 📁 routes/               # API 라우트
│   ├── users.js            # 사용자 관리
│   ├── waste.js            # 폐기물 관리
│   ├── wasteImage.js       # 이미지 업로드 & AI 분석
│   ├── communityPosts.js   # 커뮤니티 게시글
│   ├── usedItems.js        # 중고거래
│   └── ...                 # 기타 라우트들
├── 📁 scripts/              # 실행 스크립트
│   ├── start-ai-server.sh  # AI 서버 시작 (Linux/Mac)
│   └── start-ai-server.bat # AI 서버 시작 (Windows)
├── 📁 services/             # 서비스 레이어
│   └── aiService.js        # AI 서비스
├── 📁 uploads/              # 업로드된 파일들
├── server.js               # 메인 서버 파일
├── package.json            # Node.js 의존성
└── README.md              # 이 파일
```

## 🔧 주요 기능

### 👥 사용자 관리
- 회원가입/로그인
- 사용자 정보 관리
- 권한 관리 (일반 사용자/관리자)

### 🗑️ 폐기물 관리
- 폐기물 예약 시스템
- 이미지 업로드 및 AI 분석
- 수거 상태 관리
- 결제 시스템 연동

### 🤖 AI 이미지 분석
- PyTorch 모델 기반 폐기물 분류
- 재활용 가능 여부 판단
- 실시간 분석 결과 제공

### 👥 커뮤니티
- 게시글 작성/조회
- 댓글 시스템
- 좋아요 기능
- 이미지 업로드

### 🛒 중고거래
- 중고물품 등록/조회
- 댓글 및 좋아요
- 이미지 관리

## 📡 API 엔드포인트

### 사용자 관리
- `POST /api/users/register` - 회원가입
- `POST /api/users/login` - 로그인
- `GET /api/users` - 사용자 목록

### 폐기물 관리
- `POST /api/waste-image` - 이미지 업로드 & AI 분석
- `GET /api/waste-image/:id` - 이미지 조회
- `POST /api/waste-image/:id/analyze` - AI 재분석

### AI 서버
- `GET /api/waste-image/ai/status` - AI 서버 상태 확인

### 커뮤니티
- `GET /api/community-posts` - 게시글 목록
- `POST /api/community-posts` - 게시글 작성
- `POST /api/likes-community-posts/:id` - 좋아요

### 중고거래
- `GET /api/used-items` - 중고물품 목록
- `POST /api/used-items` - 중고물품 등록
- `POST /api/likes-used-items/:id` - 좋아요

## 🛠️ 개발 환경

### Node.js 의존성
- Express.js - 웹 프레임워크
- MySQL2 - 데이터베이스 연결
- Multer - 파일 업로드
- CORS - 크로스 오리진 요청
- Axios - HTTP 클라이언트

### Python 의존성 (AI 서버)
- PyTorch - 딥러닝 프레임워크
- Flask - 웹 프레임워크
- Pillow - 이미지 처리
- OpenCV - 컴퓨터 비전

## 🚨 알려진 문제점

자세한 문제점 분석은 [docs/README.md](docs/README.md)를 참고하세요.

### 주요 보안 문제
- 비밀번호 평문 저장 (bcrypt 적용 필요)
- API 키 하드코딩 (환경변수로 이동 필요)
- 인증 시스템 부재 (JWT 토큰 도입 필요)

## 📚 추가 문서

- [AI 연동 가이드](ai/README.md) - AI 서버 설정 및 사용법

## 🤝 기여하기

1. 이슈 생성 또는 기존 이슈 확인
2. 기능 브랜치 생성
3. 코드 작성 및 테스트
4. Pull Request 생성

## 📄 라이선스

이 프로젝트는 MIT 라이선스 하에 배포됩니다.
