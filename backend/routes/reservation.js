const express = require("express");
const router = express.Router();
const db = require("../config/db");

// 예약 생성 (POST /reservations)
router.post("/", (req, res) => {
  const { user_id, waste_id, scheduled_date, dropoff_location, price } = req.body;

  if (!user_id || !waste_id || !scheduled_date || !dropoff_location || !price) {
    return res.status(400).json({ error: "모든 필드를 입력해주세요." });
  }

  const sql = `INSERT INTO Reservation (user_id, waste_id, scheduled_date, dropoff_location, status, price, created_at) VALUES (?, ?, ?, ?, '예약 대기', ?, NOW())`;

  db.query(sql, [user_id, waste_id, scheduled_date, dropoff_location, price], (err, result) => {
    if (err) return res.status(500).json({ error: "예약 생성 실패", details: err });

    res.status(201).json({ message: "예약 생성 성공", reservation_id: result.insertId });
  });
});

// 예약 목록 조회 (GET /reservations)
router.get("/", (req, res) => {
  db.query("SELECT * FROM Reservation", (err, results) => {
    if (err) return res.status(500).json({ error: "예약 조회 실패", details: err });

    res.json(results);
  });
});

// 예약 취소 (DELETE /reservations/:id)
router.delete("/:id", (req, res) => {
  const { id } = req.params;

  db.query("DELETE FROM Reservation WHERE reservation_id = ?", [id], (err, result) => {
    if (err) return res.status(500).json({ error: "예약 취소 실패", details: err });

    res.json({ message: "예약 취소 완료" });
  });
});

// 예약 상태 변경 (PUT /reservations/:id/status)
router.put("/:id/status", (req, res) => {
  const { id } = req.params;
  const { status } = req.body;

  if (!status) {
    return res.status(400).json({ error: "새로운 상태를 입력해주세요." });
  }

  const validStatuses = ['예약 대기', '수거 중', '완료', '취소'];
  if (!validStatuses.includes(status)) {
    return res.status(400).json({ error: "유효한 상태 값이 아닙니다." });
  }

  const sql = "UPDATE Reservation SET status = ? WHERE reservation_id = ?";

  db.query(sql, [status, id], (err, result) => {
    if (err) {
      return res.status(500).json({ error: "예약 상태 변경 실패", details: err });
    }
    if (result.affectedRows === 0) {
      return res.status(404).json({ error: "예약을 찾을 수 없습니다." });
    }

    res.json({ message: `예약 상태 변경 완료: ${status}` });
  });
});
// 수거 상태 변경 (PUT /reservations/:id/collect-status) -> 관리자만
router.put("/:id/collect-status", (req, res) => {
  const { id } = req.params;
  const { collect_status } = req.body;

  if (!collect_status) {
    return res.status(400).json({ error: "수거 상태를 입력해주세요." });
  }

  const validCollectStatuses = ["수거 중", "완료"];
  if (!validCollectStatuses.includes(collect_status)) {
    return res.status(400).json({ error: "유효한 수거 상태 값이 아닙니다." });
  }

  const sql = "UPDATE Reservation SET collect_status = ? WHERE reservation_id = ?";

  db.query(sql, [collect_status, id], (err, result) => {
    if (err) {
      return res.status(500).json({ error: "수거 상태 변경 실패", details: err });
    }

    res.json({ message: `수거 상태 변경 완료: ${collect_status}` });
  });
});

module.exports = router;
