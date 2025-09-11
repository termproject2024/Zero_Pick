const express = require("express");
const router = express.Router();
const db = require("../config/db");
const fetch = require("node-fetch");


// ✅ 예약 목록 전체 조회
router.get("/", (req, res) => {
  db.query("SELECT * FROM WasteReservation", (err, results) => {
    if (err) {
      console.error("예약 전체 조회 실패:", err);
      res.status(500).json({ error: "데이터 조회 실패" });
    } else {
      res.json(results);
    }
  });
});

// ✅ 대형 폐기물 예약 추가 (사용자 신청용)
router.post("/", (req, res) => {
  const { name, phone, address, disposalDatetime, total_price, status } = req.body;

  db.query(
    "INSERT INTO WasteReservation (name, phone, address, disposal_datetime, total_price, status) VALUES (?, ?, ?, ?, ?, ?)",
    [name, phone, address, disposalDatetime, total_price, status],
    (err, result) => {
      if (err) {
        console.error("예약 추가 실패:", err);
        res.status(500).json({ error: "예약 추가 실패" });
      } else {
        res.json({ message: "예약 추가 완료", reservation_id: result.insertId });
      }
    }
  );
});

// ✅ 대기중 상태 예약 수 조회
router.get("/pending-count", (req, res) => {
  db.query(
    "SELECT COUNT(*) AS count FROM WasteReservation WHERE status = '대기중'",
    (err, result) => {
      if (err) {
        console.error("대기중 예약 수 조회 실패:", err);
        res.status(500).json({ error: "조회 실패" });
      } else {
        res.json({ count: result[0].count });
      }
    }
  );
});

// ✅ 완료된 예약 수 조회
router.get("/completed", (req, res) => {
  db.query(
    "SELECT COUNT(*) AS total FROM WasteReservation WHERE status = '완료'",
    (err, result) => {
      if (err) {
        console.error("완료된 예약 수 조회 실패:", err);
        res.status(500).json({ error: "조회 실패" });
      } else {
        res.json({ total: result[0].total });
      }
    }
  );
});

// ✅ 전체 수거 완료 건수
router.get("/total-waste-count", (req, res) => {
  db.query("SELECT COUNT(*) AS total FROM WasteImage", (err, result) => {
    if (err) {
      console.error("전체 수거 건수 조회 실패:", err);
      return res.status(500).json({ error: "전체 수거 건수 조회 실패" });
    }
    res.json({ total: result[0].total });
  });
});

// ✅ 수거된 품목 목록
router.get("/collected-waste", (req, res) => {
  const sql = `
    SELECT wi.reservation_id, COUNT(*) AS count
    FROM WasteImage wi
    GROUP BY wi.reservation_id
    ORDER BY wi.reservation_id DESC
  `;
  db.query(sql, (err, results) => {
    if (err) {
      console.error("수거된 품목 목록 조회 실패:", err);
      return res.status(500).json({ error: "수거 목록 조회 실패" });
    }
    res.json(results);
  });
});

// ✅ AI가 분류한 폐기물 목록 조회 (waste 테이블)
router.get("/ai-categorized", (req, res) => {
  const sql = `
    SELECT waste_id, category_id, ai_predicted_category, 
           user_corrected_category, recyclable
    FROM waste
    ORDER BY waste_id DESC
  `;
  db.query(sql, (err, results) => {
    if (err) {
      console.error("waste 테이블 조회 실패:", err);
      return res.status(500).json({ error: "폐기물 데이터 조회 실패" });
    }
    res.json(results);
  });
});

module.exports = router;
