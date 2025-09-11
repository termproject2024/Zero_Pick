const express = require("express");
const router = express.Router();
const db = require("../config/db");

// 공지사항 전체 조회 (GET /notice)
router.get("/", (req, res) => {
  db.query("SELECT * FROM notice ORDER BY created_at DESC", (err, results) => {
    if (err) return res.status(500).json({ error: "공지사항 조회 실패" });
    res.json(results);
  });
});

// 공지사항 등록 (POST /notice)
router.post("/", (req, res) => {
  const { title, content } = req.body;
  if (!title || !content) return res.status(400).json({ error: "제목과 내용을 입력해주세요" });

  db.query("INSERT INTO notice (title, content) VALUES (?, ?)", [title, content], (err, result) => {
    if (err) return res.status(500).json({ error: "공지사항 등록 실패" });
    res.status(201).json({ message: "공지사항 등록 성공", notice_id: result.insertId });
  });
});

// 공지사항 삭제 (DELETE /notice/:id)
router.delete("/:id", (req, res) => {
  const { id } = req.params;

  db.query("DELETE FROM notice WHERE notice_id = ?", [id], (err, result) => {
    if (err) return res.status(500).json({ error: "공지사항 삭제 실패" });
    res.json({ message: "공지사항 삭제 완료" });
  });
});
// 공지사항 수정 (PUT /notice/:id)
router.put("/:id", (req, res) => {
    const { id } = req.params;
    const { title, content } = req.body;
  
    if (!title || !content) {
      return res.status(400).json({ error: "제목과 내용을 모두 입력해주세요." });
    }
  
    const sql = `UPDATE notice SET title = ?, content = ? WHERE notice_id = ?`;
    db.query(sql, [title, content, id], (err, result) => {
      if (err) return res.status(500).json({ error: "공지사항 수정 실패", details: err });
  
      res.json({ message: "공지사항 수정 완료" });
    });
  });
 // 공지사항 상세 조회 (GET /notice/:id)
router.get("/:id", (req, res) => {
  const { id } = req.params;

  const sql = "SELECT * FROM notice WHERE notice_id = ?";
  db.query(sql, [id], (err, results) => {
    if (err) {
      console.error("공지사항 상세 조회 실패:", err);
      return res.status(500).json({ error: "공지사항 상세 조회 실패" });
    }
    if (results.length === 0) {
      return res.status(404).json({ error: "공지사항이 존재하지 않습니다." });
    }

    res.json(results[0]);
  });
});
 
module.exports = router;