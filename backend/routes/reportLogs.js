const express = require('express');
const router = express.Router();
const db = require('../config/db');

// 🔐 user.user_id_string을 사용하는 인증 미들웨어
const mockAuth = (req, res, next) => {
  req.uid = req.header('x-user-id') || 'admin001';  // user 테이블의 user_id_string
  next();
};

router.use(mockAuth);

// 🚨 신고 등록
router.post('/', (req, res) => {
  const { target_type, target_id, reason } = req.body;
  const sql = 'INSERT INTO report_logs (reporter_uid, target_type, target_id, reason) VALUES (?, ?, ?, ?)';
  db.query(sql, [req.uid, target_type, target_id, reason], (err, result) => {
    if (err) return res.status(500).json({ error: '신고 등록 실패' });
    res.status(201).json({ report_id: result.insertId });
  });
});

// 🔍 전체 신고 내역 조회 (관리자용)
router.get('/', (req, res) => {
  const sql = 'SELECT * FROM report_logs ORDER BY created_at DESC';
  db.query(sql, (err, results) => {
    if (err) return res.status(500).json({ error: '조회 실패' });
    res.json(results);
  });
});

module.exports = router;
