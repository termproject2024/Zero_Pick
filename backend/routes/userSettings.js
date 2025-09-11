const express = require('express');
const router = express.Router();
const db = require('../config/db');

// ✅ 인증 미들웨어 (uid는 정수형, 기본값 1)
const mockAuth = (req, res, next) => {
  req.uid = parseInt(req.header('x-user-uid')) || 1;
  next();
};

router.use(mockAuth);

// ✅ 관리자 권한 확인 미들웨어 (uid = 1만 관리자)
const isAdmin = (req, res, next) => {
  const adminUIDs = [1]; // 관리자 uid 목록
  if (adminUIDs.includes(req.uid)) {
    next();
  } else {
    res.status(403).json({ error: '관리자만 접근 가능합니다.' });
  }
};

// ✅ 사용자 설정 조회 (본인)
router.get('/', (req, res) => {
  const sql = 'SELECT * FROM user_settings WHERE uid = ?';
  db.query(sql, [req.uid], (err, results) => {
    if (err) return res.status(500).json({ error: '조회 실패' });
    res.json(results[0] || {});
  });
});

// ✅ 사용자 설정 저장 또는 수정 (UPSERT)
router.put('/', (req, res) => {
  const { dark_mode, receive_notifications } = req.body;
  const sql = `
    INSERT INTO user_settings (uid, dark_mode, receive_notifications)
    VALUES (?, ?, ?)
    ON DUPLICATE KEY UPDATE
      dark_mode = VALUES(dark_mode),
      receive_notifications = VALUES(receive_notifications)
  `;
  db.query(sql, [req.uid, dark_mode, receive_notifications], (err) => {
    if (err) return res.status(500).json({ error: '설정 저장 실패' });
    res.json({ message: '설정 저장 완료' });
  });
});

// ✅ 전체 사용자 설정 조회 (관리자 전용)
router.get('/all', isAdmin, (req, res) => {
  const sql = 'SELECT * FROM user_settings ORDER BY uid';
  db.query(sql, (err, results) => {
    if (err) return res.status(500).json({ error: '전체 조회 실패' });
    res.json(results);
  });
});

module.exports = router;
