const express = require('express');
const router = express.Router();
const db = require('../config/db');

// 🔐 mock 인증 미들웨어 (user_id = INT)
const mockAuth = (req, res, next) => {
  req.uid = parseInt(req.header('x-user-id')) || 1;
  next();
};

router.use(mockAuth);

// 💬 댓글 등록
router.post('/:item_id', (req, res) => {
  const { content } = req.body;
  const sql = 'INSERT INTO used_item_comments (item_id, uid, content) VALUES (?, ?, ?)';
  db.query(sql, [req.params.item_id, req.uid, content], (err, result) => {
    if (err) {
      console.error('❌ 댓글 등록 실패:', err);
      return res.status(500).json({ error: '댓글 등록 실패' });
    }
    res.status(201).json({ comment_id: result.insertId });
  });
});

// 💬 댓글 목록 조회 (user.user_id 기준으로 JOIN)
router.get('/:item_id', (req, res) => {
  const sql = `
    SELECT c.*, u.username 
    FROM used_item_comments c
    JOIN user u ON c.uid = u.user_id
    WHERE c.item_id = ?
    ORDER BY c.created_at ASC
  `;
  db.query(sql, [req.params.item_id], (err, results) => {
    if (err) {
      console.error('❌ 댓글 조회 실패:', err);
      return res.status(500).json({ error: '댓글 조회 실패' });
    }
    res.json(results);
  });
});

// ✏️ 댓글 수정
router.put('/:comment_id', (req, res) => {
  const { content } = req.body;
  const sql = 'UPDATE used_item_comments SET content = ? WHERE comment_id = ? AND uid = ?';
  db.query(sql, [content, req.params.comment_id, req.uid], (err) => {
    if (err) {
      console.error('❌ 댓글 수정 실패:', err);
      return res.status(500).json({ error: '댓글 수정 실패' });
    }
    res.json({ message: '수정 완료' });
  });
});

// ❌ 댓글 삭제
router.delete('/:comment_id', (req, res) => {
  const sql = 'DELETE FROM used_item_comments WHERE comment_id = ? AND uid = ?';
  db.query(sql, [req.params.comment_id, req.uid], (err) => {
    if (err) {
      console.error('❌ 댓글 삭제 실패:', err);
      return res.status(500).json({ error: '댓글 삭제 실패' });
    }
    res.json({ message: '삭제 완료' });
  });
});

module.exports = router;
