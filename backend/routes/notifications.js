// routes/notifications.js
const express = require('express');
const router = express.Router();
const db = require('../config/db');

// 🔐 인증된 사용자 uid (정수 기반)
const mockAuth = (req, res, next) => {
  req.uid = parseInt(req.header('x-user-id')) || 1; // 기본값은 1
  next();
};

router.use(mockAuth);

// 📬 사용자 알림 목록 조회
router.get('/', (req, res) => {
  const sql = 'SELECT * FROM notifications WHERE uid = ? ORDER BY created_at DESC';
  db.query(sql, [req.uid], (err, results) => {
    if (err) {
      console.error('❌ 알림 조회 실패:', err);
      return res.status(500).json({ error: '조회 실패' });
    }
    res.json(results);
  });
});

// ✅ 특정 알림 읽음 처리
router.patch('/:notification_id/read', (req, res) => {
  const sql = 'UPDATE notifications SET is_read = 1 WHERE notification_id = ? AND uid = ?';
  db.query(sql, [req.params.notification_id, req.uid], (err) => {
    if (err) {
      console.error('❌ 읽음 처리 실패:', err);
      return res.status(500).json({ error: '읽음 처리 실패' });
    }
    res.json({ message: '읽음 처리 완료' });
  });
});

module.exports = router;
