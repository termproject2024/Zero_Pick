// routes/communityposts.js
const express = require('express');
const router = express.Router();
const db = require('../config/db');

// mock 인증
const mockAuth = (req, res, next) => {
  req.user_id = req.header('x-user-id') || 'admin001';
  next();
};

router.use(mockAuth);

// 📌 전체 게시글 조회 (JOIN 없이)
router.get('/', (req, res) => {
  const sql = `
    SELECT * FROM community_posts
    ORDER BY created_at DESC
  `;
  db.query(sql, (err, results) => {
    if (err) return res.status(500).json({ error: '게시글 조회 실패' });
    res.json(results);
  });
});

// 📌 특정 게시글 조회
router.get('/:post_id', (req, res) => {
  const sql = `
    SELECT * FROM community_posts
    WHERE post_id = ?
  `;
  db.query(sql, [req.params.post_id], (err, results) => {
    if (err) return res.status(500).json({ error: '상세 조회 실패' });
    res.json(results[0]);
  });
});

// 📌 게시글 작성
router.post('/', (req, res) => {
  const { title, content } = req.body;
  const sql = `
    INSERT INTO community_posts (user_id, title, content)
    VALUES (?, ?, ?)
  `;
  db.query(sql, [req.user_id, title, content], (err, result) => {
    if (err) return res.status(500).json({ error: '게시글 작성 실패' });
    res.json({ message: '게시글 작성 완료', post_id: result.insertId });
  });
});

// 📌 게시글 삭제
router.delete('/:post_id', (req, res) => {
  const sql = `
    DELETE FROM community_posts
    WHERE post_id = ? AND user_id = ?
  `;
  db.query(sql, [req.params.post_id, req.user_id], (err) => {
    if (err) return res.status(500).json({ error: '삭제 실패' });
    res.json({ message: '삭제 완료' });
  });
});

module.exports = router;
