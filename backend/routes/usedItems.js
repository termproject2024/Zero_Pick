// routes/usedItems.js
const express = require('express');
const router = express.Router();
const db = require('../config/db');
const mockAuth = (req, res, next) => {
  req.user_id_string = req.header('x-user-id') || 'admin001';
  next();
};
router.use(mockAuth);

// 중고 게시글 목록
router.get('/', (req, res) => {
  db.query('SELECT * FROM used_items', (err, results) => {
    if (err) return res.status(500).json({ error: '불러오기 실패' });
    res.json(results);
  });
});

// 중고 게시글 등록
router.post('/', (req, res) => {
  const { title, description, price } = req.body;
  const sql = 'INSERT INTO used_items (uid, title, description, price) VALUES (?, ?, ?, ?)';
  db.query(sql, [req.user_id_string, title, description, price], (err, result) => {
    if (err) return res.status(500).json({ error: '등록 실패' });
    res.json({ message: '등록 성공', item_id: result.insertId });
  });
});

module.exports = router;
