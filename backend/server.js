require("dotenv").config();
const express = require("express");
const app = express();
const cors = require("cors");
const bodyParser = require("body-parser");

// 미들웨어 설정
app.use(cors());
app.use(bodyParser.json());
app.use(express.urlencoded({ extended: true }));
app.use('/uploads', express.static('uploads'));

// 모든 요청 로깅
app.use((req, res, next) => {
  console.log(`📱 [${new Date().toISOString()}] ${req.method} ${req.url}`);
  console.log(`📊 [Headers] ${JSON.stringify(req.headers, null, 2)}`);
  next();
});

// 간단한 연결 테스트 엔드포인트
app.get('/api/test', (req, res) => {
  console.log('🧪 [Node] 테스트 연결 요청 받음');
  res.json({ 
    message: '서버 연결 성공!', 
    timestamp: new Date().toISOString(),
    server: 'Node.js Backend'
  });
});

// 기본 라우트
app.get("/", (req, res) => {
  res.send("폐기물 관리 시스템 백엔드 실행 중!");
});

// 기존 라우트
const userRoutes = require("./routes/users");
const wasteRoutes = require("./routes/waste");
const paymentRoutes = require("./routes/payment");
const reservationRoutes = require("./routes/reservation");
const incidentRoutes = require("./routes/incident");
const wasteImageRoutes = require("./routes/wasteImage");
const adminRoutes = require("./routes/admin");
const noticeRoutes = require("./routes/notice");
const kioskRoutes = require("./routes/kiosk");
const loginRoutes = require("./routes/login");

// 신규 라우트
const usedItemsRoutes = require('./routes/usedItems');
const usedItemCommentsRoutes = require('./routes/usedItemComments');
const likesUsedItemsRoutes = require('./routes/likesUsedItems');
const usedItemImagesRoutes = require('./routes/usedItemImages');
const communityPostsRoutes = require('./routes/communityPosts');
const communityImagesRoutes = require('./routes/communityImages');
const likesCommunityPostsRoutes = require('./routes/likesCommunityPosts');
const wasteRequestsRoutes = require('./routes/wasteRequests');
const notificationsRoutes = require('./routes/notifications');
const userSettingsRoutes = require('./routes/userSettings');
const reportLogsRoutes = require('./routes/reportLogs');
const addressRoutes = require('./routes/addresses');

// 라우터 등록
app.use("/api/users", userRoutes);
app.use("/api/waste", wasteRoutes);
app.use("/api/payments", paymentRoutes);
app.use("/api/reservation", reservationRoutes);
app.use("/api/incident", incidentRoutes);
app.use("/api/waste-image", wasteImageRoutes);
app.use("/api/admin", adminRoutes);
app.use("/api/notice", noticeRoutes);
app.use("/api/kiosk", kioskRoutes);
app.use("/api/login", loginRoutes);
app.use('/api/addresses', addressRoutes);

// 신규 라우터 등록
app.use("/api/used-items", usedItemsRoutes);
app.use("/api/used-item-comments", usedItemCommentsRoutes);
app.use("/api/likes-used-items", likesUsedItemsRoutes);
app.use("/api/used-item-images", usedItemImagesRoutes);
app.use("/api/community-posts", communityPostsRoutes);
app.use("/api/community-images", communityImagesRoutes);
app.use("/api/likes-community-posts", likesCommunityPostsRoutes);
app.use("/api/waste-requests", wasteRequestsRoutes);
app.use("/api/notifications", notificationsRoutes);
app.use("/api/user-settings", userSettingsRoutes);
app.use("/api/report-logs", reportLogsRoutes);

// 서버 실행
const PORT = process.env.PORT || 3001;
app.listen(PORT, '0.0.0.0', () => {
  console.log(`🚀 서버 실행 중: http://0.0.0.0:${PORT}`);
  console.log(`🌐 로컬 접속: http://localhost:${PORT}`);
  console.log(`📱 네트워크 접속: http://[PC_IP]:${PORT}`);
  console.log(`📊 모든 요청이 로그로 출력됩니다.`);
});