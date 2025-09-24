const express = require("express");
const router = express.Router();
const db = require("../config/db");
const axios = require("axios");

const TOSS_SECRET_KEY = "test_gsk_docs_OaPz8L5KdmQXkzRz3y47BMw6"; // 테스트 Secret Key (서버 전용)
const TOSS_CLIENT_KEY = "test_gck_docs_Ovk5rk1EwkEbP0W43n07xlzm"; // 테스트 Client Key (웹 위젯용)

// 결제 내역 전체 조회 (GET /api/payments)
router.get("/", (req, res) => {
  db.query("SELECT * FROM Payment", (err, results) => {
    if (err) return res.status(500).json({ error: "결제 내역 조회 실패" });
    res.json(results);
  });
});

// 결제 위젯을 띄우는 체크아웃 페이지 (GET /api/payments/checkout)
router.get("/checkout", (req, res) => {
  const amount = Number(req.query.amount || 0);
  const orderName = String(req.query.orderName || "주문");
  const customerName = String(req.query.customerName || "고객");
  const orderId = `order_${Date.now()}_${Math.random().toString(36).slice(2, 9)}`;

  // 앱 딥링크 콜백 (브라우저 → 앱)
  const baseCallback = "myapp://payments/toss";

  const successUrl = `${baseCallback}/success`;
  const failUrl = `${baseCallback}/fail`;
  
  console.log("=== 딥링크 URL 생성 ===");
  console.log("successUrl:", successUrl);
  console.log("failUrl:", failUrl);
  console.log("orderId:", orderId);
  console.log("amount:", amount);

  const html = `<!doctype html>
<html lang="ko">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>Toss Checkout</title>
  <script src="https://js.tosspayments.com/v1/payment-widget"></script>
  <style>
    body{font-family:system-ui,-apple-system,Segoe UI,Roboto,Apple SD Gothic Neo,Noto Sans KR,sans-serif;margin:0;padding:20px}
    #wrap{max-width:420px;margin:0 auto}
    #pay{display:block;width:100%;padding:14px 18px;background:#3182f6;color:#fff;border:none;border-radius:8px;font-size:16px;margin-top:16px}
  </style>
  </head>
<body>
  <div id="wrap">
    <h3>결제 진행 중...</h3>
    <div id="payment-method"></div>
    <div id="agreement" style="margin-top:12px"></div>
    <button id="pay">결제하기</button>
  </div>
  <script>
    (async function(){
      const clientKey = ${JSON.stringify(TOSS_CLIENT_KEY)};
      const customerKey = 'test_customer_' + Math.random().toString(36).slice(2,8);
      const amount = ${JSON.stringify(amount)};
      const orderId = ${JSON.stringify(orderId)};
      const orderName = ${JSON.stringify(orderName)};
      const successUrl = ${JSON.stringify(successUrl)};
      const failUrl = ${JSON.stringify(failUrl)};

      const paymentWidget = PaymentWidget(clientKey, customerKey);
      await paymentWidget.renderPaymentMethods('#payment-method', { value: amount, currency: 'KRW' }, { variantKey: 'DEFAULT' });
      await paymentWidget.renderAgreement('#agreement');

      document.getElementById('pay').addEventListener('click', async () => {
        try {
          await paymentWidget.requestPayment({
            orderId: orderId,
            orderName: orderName,
            successUrl: successUrl,
            failUrl: failUrl
          });
        } catch (err) {
          console.log('[widget] requestPayment error', err);
          alert('결제창 오류: ' + (err && (err.message||err.code) || 'Unknown'));
        }
      });
    })();
  </script>
</body>
</html>`;

  res.setHeader("Content-Type", "text/html; charset=utf-8");
  res.send(html);
});

// 토스 결제 요청 (POST /api/payments)
router.post("/", async (req, res) => {
  const { amount, orderName, customerName, customerEmail } = req.body;

  if (!amount || !orderName || !customerName) {
    return res.status(400).json({ error: "필수 필드가 누락되었습니다." });
  }

  try {
    const orderId = `order_${Date.now()}_${Math.random().toString(36).substr(2, 9)}`;

    // 앱 딥링크 콜백 (브라우저 → 앱)
    const baseCallback = "myapp://payments/toss";

    const response = await axios.post(
      "https://api.tosspayments.com/v1/payments",
      {
        amount,
        currency: "KRW",
        orderId,
        orderName,
        customerName,
        customerEmail: customerEmail || `${customerName}@example.com`,
        successUrl: `${baseCallback}/success`,
        failUrl: `${baseCallback}/fail`,
      },
      {
        headers: {
          Authorization: `Basic ${Buffer.from(`${TOSS_SECRET_KEY}:`).toString("base64")}`,
          "Content-Type": "application/json",
        },
      }
    );

    console.log("토스 결제 요청 성공:", response.data);
    res.json({
      checkoutUrl: response.data.checkoutUrl,
      orderId,
      amount,
    });
  } catch (error) {
    const status = error.response?.status || 500;
    const data = error.response?.data || { message: error.message };
    console.error("결제 요청 실패:", data);
    res.status(status).json({
      error: "토스 결제 요청 실패",
      details: data,
    });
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

// 토스 결제 성공 콜백 (GET /api/payments/toss/success)
router.get("/toss/success", async (req, res) => {
  const { paymentKey, orderId, amount } = req.query;

  if (!paymentKey || !orderId || !amount) {
    return res.status(400).send("<h3>필수 파라미터 누락</h3>");
  }

  try {
    // 딥링크 플로우에서는 앱이 /confirm 호출을 수행하므로 여기서는 안내만
    const html = `<!doctype html>
<html lang="ko">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>결제 완료</title>
  <style>
    body{font-family:system-ui,-apple-system,Segoe UI,Roboto,Apple SD Gothic Neo,Noto Sans KR,sans-serif;margin:0;padding:20px;text-align:center}
    .success{color:#3182f6;font-size:24px;margin:20px 0}
    .message{color:#666;font-size:16px;margin:10px 0}
  </style>
</head>
<body>
  <div class="success">✅ 결제가 완료되었습니다!</div>
  <div class="message">앱으로 이동 중...</div>
  <script>
    // 딥링크로 앱 이동
    setTimeout(() => {
      try {
        // 앱으로 이동
        window.location.href = 'myapp://payments/toss/success?paymentKey=${paymentKey}&orderId=${orderId}&amount=${amount}';
        
        // 2초 후 WebView 닫기 시도
        setTimeout(() => {
          try {
            window.close();
          } catch (e) {
            console.log('window.close() 실패:', e);
            // window.close()가 실패하면 페이지를 빈 페이지로 교체
            document.body.innerHTML = '<div style="text-align:center;padding:20px;color:#666;">결제 완료<br/>이 창을 닫아주세요.</div>';
          }
        }, 2000);
      } catch (e) {
        console.log('딥링크 이동 실패:', e);
        document.body.innerHTML = '<div style="text-align:center;padding:20px;color:#666;">결제 완료<br/>앱을 확인해주세요.</div>';
      }
    }, 1000);
  </script>
</body>
</html>`;
    
    res.send(html);
  } catch (error) {
    console.error("결제 승인 실패:", error.response?.data || error.message);
    res.status(500).send("<h3>결제 승인 실패</h3><p>관리자에게 문의해주세요.</p>");
  }
});

// 토스 결제 실패 콜백 (GET /api/payments/toss/fail)
router.get("/toss/fail", (req, res) => {
  console.log("토스 결제 실패 콜백:", req.query);
  
  const html = `<!doctype html>
<html lang="ko">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>결제 실패</title>
  <style>
    body{font-family:system-ui,-apple-system,Segoe UI,Roboto,Apple SD Gothic Neo,Noto Sans KR,sans-serif;margin:0;padding:20px;text-align:center}
    .fail{color:#e74c3c;font-size:24px;margin:20px 0}
    .message{color:#666;font-size:16px;margin:10px 0}
  </style>
</head>
<body>
  <div class="fail">❌ 결제가 실패하거나 취소되었습니다.</div>
  <div class="message">앱으로 이동 중...</div>
  <script>
    // 딥링크로 앱 이동
    setTimeout(() => {
      try {
        // 앱으로 이동
        window.location.href = 'myapp://payments/toss/fail';
        
        // 2초 후 WebView 닫기 시도
        setTimeout(() => {
          try {
            window.close();
          } catch (e) {
            console.log('window.close() 실패:', e);
            // window.close()가 실패하면 페이지를 빈 페이지로 교체
            document.body.innerHTML = '<div style="text-align:center;padding:20px;color:#666;">결제 실패<br/>이 창을 닫아주세요.</div>';
          }
        }, 2000);
      } catch (e) {
        console.log('딥링크 이동 실패:', e);
        document.body.innerHTML = '<div style="text-align:center;padding:20px;color:#666;">결제 실패<br/>앱을 확인해주세요.</div>';
      }
    }, 1000);
  </script>
</body>
</html>`;
  
  res.send(html);
});

// 앱이 호출하는 결제 승인 API (POST /api/payments/confirm)
router.post("/confirm", async (req, res) => {
  console.log("=== 결제 승인 요청 받음 ===");
  console.log("요청 본문:", req.body);
  
  const { paymentKey, orderId, amount } = req.body || {};
  if (!paymentKey || !orderId || !amount) {
    console.log("필수 필드 누락:", { paymentKey: !!paymentKey, orderId: !!orderId, amount: !!amount });
    return res.status(400).json({ error: "필수 필드가 누락되었습니다." });
  }
  
  try {
    console.log("토스 API에 승인 요청 전송 중...");
    const confirm = await axios.post(
      "https://api.tosspayments.com/v1/payments/confirm",
      { paymentKey, orderId, amount: Number(amount) },
      { headers: { Authorization: `Basic ${Buffer.from(`${TOSS_SECRET_KEY}:`).toString("base64")}`, "Content-Type": "application/json" } }
    );

    console.log("토스 API 응답:", confirm.data);

    const sql = `INSERT INTO Payment (order_id, amount, payment_method, payment_status, created_at)
                 VALUES (?, ?, ?, '결제 완료', NOW())`;
    db.query(sql, [orderId, Number(amount), '카드'], (err) => {
      if (err) console.error("DB 저장 실패:", err);
    });

    res.json({ result: "OK", data: confirm.data });
  } catch (error) {
    const status = error.response?.status || 500;
    const data = error.response?.data || { message: error.message };
    console.error("결제 승인 실패:", data);
    res.status(status).json({ error: "결제 승인 실패", details: data });
  }
});

module.exports = router;