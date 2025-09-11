// routes/usedItemImages.js
const express = require('express');
const router = express.Router();
const multer = require('multer');
const path = require('path');
const db = require('../config/db');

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

// 중고 이미지 업로드
router.post('/:item_id', upload.array('images', 5), (req, res) => {
  const { item_id } = req.params;
  const files = req.files;

  if (!files || files.length === 0) {
    return res.status(400).json({ error: '이미지가 없습니다.' });
  }

  const values = files.map(file => [item_id, file.path.replace('\\', '/')]);
  const sql = 'INSERT INTO used_item_images (item_id, image_path) VALUES ?';

  db.query(sql, [values], (err) => {
    if (err) return res.status(500).json({ error: '이미지 저장 실패' });
    res.status(201).json({ message: '이미지 업로드 성공' });
  });
});

// 이미지 조회
router.get('/:item_id', (req, res) => {
  const sql = 'SELECT * FROM used_item_images WHERE item_id = ?';
  db.query(sql, [req.params.item_id], (err, results) => {
    if (err) return res.status(500).json({ error: '이미지 조회 실패' });
    res.json(results);
  });
});

module.exports = router;
