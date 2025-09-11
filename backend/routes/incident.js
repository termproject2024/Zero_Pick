const express = require('express');
const router = express.Router();
const db = require('../config/db');

// 예약 목록 조회
router.get('/', (req, res) => {
  db.query('SELECT * FROM Reservation', (err, results) => {
    if (err) res.status(500).json({ error: err.message });
    else res.json(results);
  });
});

// 예약 생성
router.post('/', (req, res) => {
  const { user_id, kiosk_id, waste_id, scheduled_date, dropoff_location, price } = req.body;
  db.query(
    'INSERT INTO Reservation (user_id, kiosk_id, waste_id, scheduled_date, dropoff_location, price) VALUES (?, ?, ?, ?, ?, ?)',
    [user_id, kiosk_id, waste_id, scheduled_date, dropoff_location, price],
    (err, result) => {
      if (err) res.status(500).json({ error: err.message });
      else res.json({ message: '예약 완료', reservation_id: result.insertId });
    }
  );
});

module.exports = router;
