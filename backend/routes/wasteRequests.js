const express = require('express');
const router = express.Router();
const db = require('../config/db');

// UID 인증 (기본은 그대로 둠)
const mockAuth = (req, res, next) => {
  req.uid = parseInt(req.header('x-user-uid')) || 0;
  next();
};

router.use(mockAuth);

// ✅ 수거 요청 등록
router.post('/', (req, res) => {
  const { selected_address_id, waste_description } = req.body;
  const sql = 'INSERT INTO waste_requests (uid, selected_address_id, waste_description) VALUES (?, ?, ?)';
  db.query(sql, [req.uid, selected_address_id, waste_description], (err, result) => {
    if (err) return res.status(500).json({ error: '요청 등록 실패' });
    res.status(201).json({ request_id: result.insertId });
  });
});

// ✅ 내 요청 목록만 조회 (기존 유지)
router.get('/', (req, res) => {
  const sql = `SELECT wr.*, a.address 
               FROM waste_requests wr
               LEFT JOIN addresses a ON wr.selected_address_id = a.address_id
               WHERE wr.uid = ? ORDER BY wr.requested_at DESC`;
  db.query(sql, [req.uid], (err, results) => {
    if (err) return res.status(500).json({ error: '조회 실패' });
    res.json(results);
  });
});

// ✅ 전체 요청 목록 조회 (모두 다 뜨게!)
router.get('/all', (req, res) => {
  const sql = `SELECT wr.*, a.address 
               FROM waste_requests wr
               LEFT JOIN addresses a ON wr.selected_address_id = a.address_id
               ORDER BY wr.requested_at DESC`;
  db.query(sql, (err, results) => {
    if (err) return res.status(500).json({ error: '전체 요청 조회 실패' });
    res.json(results);
  });
});

module.exports = router;
