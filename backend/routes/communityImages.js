const express = require('express');
const router = express.Router();
const multer = require('multer');
const path = require('path');
const db = require('../config/db');

// 이미지 저장 설정
const storage = multer.diskStorage({
  destination: (req, file, cb) => {
    cb(null, 'uploads/');
  },
  filename: (req, file, cb) => {
    const ext = path.extname(file.originalname);
    cb(null, Date.now() + '-' + file.fieldname + ext);
  }
});

const upload = multer({ storage });

// 📸 커뮤니티 이미지 업로드
router.post('/:post_id', upload.array('images', 5), (req, res) => {
  const { post_id } = req.params;
  const files = req.files;

  if (!files?.length) {
    return res.status(400).json({ error: '이미지가 없습니다.' });
  }

  const values = files.map(file => [post_id, file.path.replace(/\\/g, '/')]);
  const sql = 'INSERT INTO community_images (post_id, image_path) VALUES ?';

  db.query(sql, [values], (err) => {
    if (err) return res.status(500).json({ error: '이미지 저장 실패' });
    res.status(201).json({ message: '이미지 업로드 성공' });
  });
});

// 📸 게시글별 이미지 조회
router.get('/:post_id', (req, res) => {
  const sql = 'SELECT * FROM community_images WHERE post_id = ?';
  db.query(sql, [req.params.post_id], (err, results) => {
    if (err) return res.status(500).json({ error: '이미지 조회 실패' });
    res.json(results);
  });
});

// ✅ 전체 이미지 조회 추가
router.get('/', (req, res) => {
  const sql = 'SELECT * FROM community_images';
  db.query(sql, (err, results) => {
    if (err) return res.status(500).json({ error: '전체 이미지 조회 실패' });
    res.json(results);
  });
});

module.exports = router;
