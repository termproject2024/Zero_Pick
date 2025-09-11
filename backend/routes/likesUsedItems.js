const express = require('express');
const router = express.Router();
const db = require('../config/db');

// 🔐 인증된 사용자 uid (user.user_id_string 사용)
const mockAuth = (req, res, next) => {
  req.uid = req.header('x-user-id') || 'admin001'; // user_id_string 값
  next();
};

router.use(mockAuth);

// 👍 좋아요 추가
router.post('/:item_id', (req, res) => {
  const sql = 'INSERT IGNORE INTO likes_used_items (uid, item_id) VALUES (?, ?)';
  db.query(sql, [req.uid, req.params.item_id], (err) => {
    if (err) return res.status(500).json({ error: '좋아요 실패' });
    res.status(201).json({ message: '좋아요 완료' });
  });
});

// 👎 좋아요 취소
router.delete('/:item_id', (req, res) => {
  const sql = 'DELETE FROM likes_used_items WHERE uid = ? AND item_id = ?';
  db.query(sql, [req.uid, req.params.item_id], (err) => {
    if (err) return res.status(500).json({ error: '좋아요 취소 실패' });
    res.json({ message: '좋아요 취소 완료' });
  });
});

// 🔢 좋아요 수 조회
router.get('/count/:item_id', (req, res) => {
  const sql = 'SELECT COUNT(*) AS count FROM likes_used_items WHERE item_id = ?';
  db.query(sql, [req.params.item_id], (err, results) => {
    if (err) return res.status(500).json({ error: '조회 실패' });
    res.json(results[0]);
  });
});

module.exports = router;
