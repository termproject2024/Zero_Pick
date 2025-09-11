const express = require("express");
const router = express.Router();
const db = require("../config/db");

// 관리자 로그인 (POST /admin/login)
router.post("/login", (req, res) => {
  const { user_id_string, password } = req.body;

  if (!user_id_string || !password) {
    return res.status(400).json({ error: "아이디와 비밀번호를 입력해주세요." });
  }

  const sql = `SELECT * FROM user WHERE user_id_string = ? AND role = 'admin'`;

  db.query(sql, [user_id_string], (err, results) => {
    if (err) {
      console.error("DB 조회 실패:", err);
      return res.status(500).json({ error: "서버 오류", details: err });
    }

    if (results.length === 0) {
      return res.status(401).json({ error: "관리자 계정을 찾을 수 없습니다." });
    }

    const admin = results[0];

    // bcrypt 제거된 버전: 평문 비교
    if (password === admin.password) {
      res.json({ message: "로그인 성공", admin });
    } else {
      res.status(401).json({ error: "비밀번호가 일치하지 않습니다." });
    }
  });
});

// 예약 상태 변경 (PUT /admin/reservations/:id)
router.put("/reservations/:id", (req, res) => {
  const { id } = req.params;
  const { status } = req.body;

  if (!status) {
    return res.status(400).json({ error: "상태를 입력해주세요." });
  }

  const sql = `UPDATE Reservation SET status = ? WHERE reservation_id = ?`;

  db.query(sql, [status, id], (err, result) => {
    if (err) return res.status(500).json({ error: "예약 상태 변경 실패", details: err });

    res.json({ message: "예약 상태 변경 완료" });
  });
});

// 신고 상태 변경 (PUT /admin/incidents/:id)
router.put("/incidents/:id", (req, res) => {
  const { id } = req.params;
  const { status } = req.body;

  if (!status) {
    return res.status(400).json({ error: "상태를 입력해주세요." });
  }

  const sql = `UPDATE Incident SET status = ? WHERE incident_id = ?`;

  db.query(sql, [status, id], (err, result) => {
    if (err) return res.status(500).json({ error: "신고 상태 변경 실패", details: err });

    res.json({ message: "신고 상태 변경 완료" });
  });
});

module.exports = router;
