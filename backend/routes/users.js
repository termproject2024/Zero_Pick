const express = require("express");
const router = express.Router();
const db = require("../config/db");

// ✅ 사용자 전체 목록 조회
router.get("/", (req, res) => {
  const sql = `
    SELECT user_id, username, apartment_number, email, phone_number, role 
    FROM user
  `;
  db.query(sql, (err, results) => {
    if (err) {
      console.error("사용자 목록 조회 실패:", err);
      return res.status(500).json({ error: "사용자 목록 조회 실패", details: err });
    }
    res.json(results);
  });
});

// ✅ 사용자 수동 추가 (관리자 페이지용)
router.post("/", (req, res) => {
  const { username, apartment_number, email, phone_number, role } = req.body;

  const sql = `
    INSERT INTO user (username, apartment_number, email, phone_number, role) 
    VALUES (?, ?, ?, ?, ?)
  `;

  db.query(sql, [username, apartment_number, email, phone_number, role], (err, result) => {
    if (err) {
      console.error("사용자 추가 실패:", err);
      return res.status(500).json({ error: "사용자 추가 실패" });
    }

    res.json({ message: "사용자 추가 완료", user_id: result.insertId });
  });
});

// ✅ 회원가입 (추가 정보 포함, 평문 비밀번호)
router.post("/register", (req, res) => {
  const {
    user_id_string,
    password,
    username,
    email,
    phone_number,
    apartment_number,
  } = req.body;

  if (
    !user_id_string ||
    !password ||
    !username ||
    !email ||
    !phone_number ||
    !apartment_number
  ) {
    return res.status(400).json({ error: "모든 필수 정보를 입력해주세요." });
  }

  const role = "user";

  const sql = `
    INSERT INTO user (
      user_id_string, password, username, email, phone_number, apartment_number, role, created_at
    )
    VALUES (?, ?, ?, ?, ?, ?, ?, NOW())
  `;

  db.query(
    sql,
    [
      user_id_string,
      password,
      username,
      email,
      phone_number,
      apartment_number,
      role,
    ],
    (err, result) => {
      if (err) {
        console.error("회원가입 실패:", err);
        return res.status(500).json({ error: "회원가입 실패", details: err });
      }

      res.status(201).json({ message: "회원가입 성공", user_id: result.insertId });
    }
  );
});

// ✅ 로그인 (평문 비교)
router.post("/login", (req, res) => {
  const { user_id_string, password } = req.body;

  if (!user_id_string || !password) {
    return res.status(400).json({ error: "아이디와 비밀번호를 입력해주세요." });
  }

  const sql = "SELECT * FROM user WHERE user_id_string = ?";

  db.query(sql, [user_id_string], (err, results) => {
    if (err) return res.status(500).json({ error: "로그인 실패" });

    if (results.length === 0) {
      return res.status(401).json({ error: "아이디 또는 비밀번호가 일치하지 않습니다." });
    }

    const user = results[0];

    if (password !== user.password) {
      return res.status(401).json({ error: "아이디 또는 비밀번호가 일치하지 않습니다." });
    }

    res.json({
      message: "로그인 성공",
      user: {
        user_id: user.user_id,
        user_id_string: user.user_id_string,
        username: user.username,
        role: user.role,
      },
    });
  });
});

// ✅ 비밀번호 변경 (평문 비교 및 업데이트)
router.post("/change-password", (req, res) => {
  const { user_id_string, current_password, new_password } = req.body;

  if (!user_id_string || !current_password || !new_password) {
    return res.status(400).json({
      error: "아이디, 현재 비밀번호, 새 비밀번호를 모두 입력해주세요.",
    });
  }

  const sql = "SELECT password FROM user WHERE user_id_string = ?";

  db.query(sql, [user_id_string], (err, results) => {
    if (err) return res.status(500).json({ error: "비밀번호 조회 실패" });

    if (results.length === 0) {
      return res.status(404).json({ error: "사용자를 찾을 수 없습니다." });
    }

    const currentStoredPassword = results[0].password;

    if (current_password !== currentStoredPassword) {
      return res.status(400).json({ error: "현재 비밀번호가 일치하지 않습니다." });
    }

    const updateSql = "UPDATE user SET password = ? WHERE user_id_string = ?";

    db.query(updateSql, [new_password, user_id_string], (err, result) => {
      if (err) return res.status(500).json({ error: "비밀번호 변경 실패" });

      res.json({ message: "비밀번호 변경 성공" });
    });
  });
});

module.exports = router;