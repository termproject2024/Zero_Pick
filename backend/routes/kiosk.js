const express = require("express");
const router = express.Router();
const db = require("../config/db");

// 고장난 키오스크 개수 반환
router.get("/faulty", (req, res) => {
  db.query("SELECT COUNT(*) AS total FROM kiosk WHERE status = '고장'", (err, result) => {
    if (err) {
      console.error("고장 키오스크 조회 실패:", err);
      res.status(500).json({ error: "조회 실패" });
    } else {
      res.json({ total: result[0].total });
    }
  });
});

// 기본 라우트
router.get('/', (req, res) => {
  res.send('키오스크 API 작동 중');
});

module.exports = router;
