const express = require("express");
const router = express.Router();
const db = require("../config/db");
const axios = require("axios");

const TOSS_SECRET_KEY = "test_gsk_docs_OaPz8L5KdmQXkzRz3y47BMw6 ";  // 실제 토스 Secret Key로 교체

// 결제 내역 전체 조회 (GET /api/payments)
router.get("/", (req, res) => {
  db.query("SELECT * FROM Payment", (err, results) => {
    if (err) return res.status(500).json({ error: "결제 내역 조회 실패" });
    res.json(results);
  });
});

// 토스 결제 요청 (POST /api/payments)
router.post("/", async (req, res) => {
  const { reservation_id, amount, payment_method, customer_name } = req.body;
  
  if (!reservation_id || !amount || !payment_method || !customer_name) {
    return res.status(400).json({ error: "모든 필드를 입력하세요." });
  }

  try {
    const response = await axios.post(
      "https://api.tosspayments.com/v1/payments",
      {
        amount,
        orderId: `${Date.now()}`,
        orderName: "폐기물 수거 신청",
        customerName: customer_name,
        successUrl: "http://0.0.0.0:3000/api/payments/toss/success",
        failUrl: "http://0.0.0.0:3000/api/payments/toss/fail",
      },
      {
        headers: {
          Authorization: `Basic ${Buffer.from(`${TOSS_SECRET_KEY}:`).toString("base64")}`,
          "Content-Type": "application/json",
        },
      }
    );
    
    res.json(response.data);
  } catch (error) {
    console.error("결제 요청 실패:", error.response?.data || error.message);
    res.status(500).json({ error: "토스 결제 요청 실패", details: error.message });
  }
});

// 결제 상태 업데이트 (PUT /api/payments/:id)
router.put("/:id", (req, res) => {
  const { id } = req.params;
  const { payment_status } = req.body;

  if (!payment_status) {
    return res.status(400).json({ error: "결제 상태를 입력해주세요." });
  }

  const sql = `UPDATE Payment SET payment_status = ? WHERE payment_id = ?`;

  db.query(sql, [payment_status, id], (err, result) => {
    if (err) return res.status(500).json({ error: "결제 상태 변경 실패", details: err });
    res.json({ message: "결제 상태 변경 완료" });
  });
});

// 토스 결제 성공 콜백 (POST /api/payments/toss/success)
router.post("/toss/success", (req, res) => {
  const { orderId, amount, paymentKey } = req.body;
  
  if (!orderId || !amount || !paymentKey) {
    return res.status(400).json({ error: "필수 파라미터 누락" });
  }

  // DB에 결제 내역 저장
  const sql = `
    INSERT INTO Payment (order_id, amount, payment_method, payment_status, created_at)
    VALUES (?, ?, ?, '결제 완료', NOW())
  `;

  db.query(sql, [orderId, amount, '카드'], (err) => {
    if (err) {
      console.error("DB 저장 실패:", err);
      return res.status(500).json({ error: "DB 저장 실패" });
    }
    
    console.log("토스 결제 성공:", { orderId, amount, paymentKey });
    res.json({ message: "결제 성공 처리 완료" });
  });
});

// 토스 결제 실패 콜백 (POST /api/payments/toss/fail)
router.post("/toss/fail", (req, res) => {
  console.log("토스 결제 실패 콜백:", req.body);
  res.json({ message: "결제 실패 처리 완료" });
});

module.exports = router;