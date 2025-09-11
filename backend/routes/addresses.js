const express = require('express');
const router = express.Router();
const db = require('../config/db');

// ✅ 주소 전체 조회 (uid 필터 제거)
router.get('/', (req, res) => {
  const sql = 'SELECT * FROM addresses';
  db.query(sql, (err, results) => {
    if (err) return res.status(500).json({ error: '조회 실패' });
    res.json(results);
  });
});

// ✅ 주소 추가 (uid는 여전히 사용자가 필요함)
const mockAuth = (req, res, next) => {
  req.uid = parseInt(req.header('x-user-uid')) || 1;
  next();
};
router.use(mockAuth);

router.post('/', (req, res) => {
  const { address, is_default } = req.body;
  const sql = 'INSERT INTO addresses (uid, address, is_default) VALUES (?, ?, ?)';
  db.query(sql, [req.uid, address, is_default], (err, result) => {
    if (err) return res.status(500).json({ error: '추가 실패' });
    res.json({ message: '주소 추가 완료', address_id: result.insertId });
  });
});

module.exports = router;
