const express = require('express');
const router = express.Router();
const db = require('../config/db'); // DB 연결 유지
const multer = require('multer');
const path = require('path');
const fs = require('fs');
const fetch = require("node-fetch");
const aiService = require('../services/aiService');

const uploadDir = 'uploads';
if (!fs.existsSync(uploadDir)) fs.mkdirSync(uploadDir);

const storage = multer.diskStorage({
  destination: (req, file, cb) => cb(null, 'uploads/'),
  filename: (req, file, cb) => {
    const uniqueName = Date.now() + '-' + file.originalname;
    cb(null, uniqueName);
  },
});

const upload = multer({ 
  storage,
  fileFilter: (req, file, cb) => {
    const ext = path.extname(file.originalname).toLowerCase();
    if (!['.jpg', '.jpeg', '.png'].includes(ext)) {
      return cb(new Error('이미지 파일만 업로드 가능합니다.'));
    }
    cb(null, true);
  }
});

// -----------------------------
// ✅ 기존 POST /api/waste-image
// -----------------------------
router.post('/', upload.single('waste_image'), async (req, res) => {
  const { reservation_id, enable_ai_analysis = 'true' } = req.body;

  if (!req.file) return res.status(400).json({ error: '이미지 파일이 없습니다.' });

  const image_path = req.file.path;
  let aiAnalysisResult = null;

  try {
    if (enable_ai_analysis === 'true') {
      console.log('🤖 AI 분석 시작...');
      aiAnalysisResult = await aiService.analyzeImage(image_path, 'waste_classification');
    }

    // DB 저장: FK 오류 방지 위해 존재하는 reservation_id 사용
    const insertQuery = `
      INSERT INTO wasteimage (reservation_id, image_path) 
      VALUES (?, ?)
    `;

    db.query(insertQuery, [reservation_id, image_path], (err, result) => {
      if (err) {
        console.error('DB 저장 오류:', err);
        return res.status(500).json({ error: 'DB 오류', details: err.message });
      }

      const responseData = {
        message: '이미지 업로드 성공',
        image_id: result.insertId,
        image_path,
        ai_analysis: aiAnalysisResult || null
      };
      res.json(responseData);
    });

  } catch (error) {
    console.error('❌ 이미지 업로드 중 오류:', error);
    res.status(500).json({ error: error.message });
  }
});

// -----------------------------
// 🔹 DB 없이 테스트용 POST /api/waste-image/test
// -----------------------------
router.post('/test', upload.single('waste_image'), async (req, res) => {
  console.log('📱 [Node] 테스트 이미지 업로드 요청 받음');
  
  if (!req.file) {
    console.log('❌ [Node] 이미지 파일이 없음');
    return res.status(400).json({ error: '이미지 파일이 없습니다.' });
  }

  const image_path = req.file.path;
  console.log(`📁 [Node] 이미지 저장됨: ${image_path}`);
  console.log(`📊 [Node] 파일 크기: ${req.file.size} bytes`);

  try {
    console.log('🤖 [Node] AI 서비스로 분석 요청 전송');
    const aiResult = await aiService.analyzeImage(image_path, 'waste_classification');
    console.log('✅ [Node] AI 분석 완료');

    const response = {
      message: '테스트용 이미지 업로드 + AI 분석 완료',
      image_path,
      ai_analysis: aiResult
    };
    
    console.log('📤 [Node] 클라이언트로 응답 전송');
    res.json(response);

  } catch (error) {
    console.error('💥 [Node] AI 분석 실패:', error.message);
    res.status(500).json({
      message: 'AI 분석 실패',
      error: error.message
    });
  }
});

// -----------------------------
// GET /api/waste-image/:reservation_id
// -----------------------------
router.get('/:reservation_id', (req, res) => {
  const sql = 'SELECT * FROM wasteimage WHERE reservation_id = ?';
  db.query(sql, [req.params.reservation_id], (err, results) => {
    if (err) {
      console.error('이미지 조회 실패:', err);
      return res.status(500).json({ error: '이미지 조회 실패' });
    }
    res.json(results);
  });
});

// -----------------------------
// POST /api/waste-image/:image_id/analyze
// -----------------------------
router.post('/:image_id/analyze', async (req, res) => {
  const { image_id } = req.params;

  try {
    const selectQuery = 'SELECT * FROM wasteimage WHERE image_id = ?';
    db.query(selectQuery, [image_id], async (err, results) => {
      if (err) return res.status(500).json({ error: '이미지 조회 실패', details: err.message });
      if (results.length === 0) return res.status(404).json({ error: '이미지를 찾을 수 없습니다.' });

      const imageData = results[0];
      const aiResult = await aiService.analyzeImage(imageData.image_path, 'waste_classification');

      const updateQuery = 'UPDATE wasteimage SET ai_analysis_data = ? WHERE image_id = ?';
      db.query(updateQuery, [JSON.stringify(aiResult), image_id], (updateErr) => {
        if (updateErr) return res.status(500).json({ error: '분석 결과 저장 실패', details: updateErr.message });

        res.json({ message: 'AI 분석 완료', image_id, ai_analysis: aiResult });
      });
    });

  } catch (error) {
    res.status(500).json({ error: 'AI 재분석 실패', details: error.message });
  }
});

// -----------------------------
// GET /api/waste-image/ai/status
// -----------------------------
router.get('/ai/status', async (req, res) => {
  try {
    const isConnected = await aiService.checkConnection();
    res.json({
      ai_server_connected: isConnected,
      ai_server_url: process.env.AI_SERVER_URL || 'http://localhost:8000',
      timestamp: new Date().toISOString()
    });
  } catch (error) {
    res.status(500).json({
      ai_server_connected: false,
      error: error.message,
      timestamp: new Date().toISOString()
    });
  }
});

module.exports = router;
