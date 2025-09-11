from flask import Flask, request, jsonify
from flask_cors import CORS
from ultralytics import YOLO
from PIL import Image
import os
from datetime import datetime
import numpy as np
import torch
import cv2

# --- Flask 앱 설정 ---
app = Flask(__name__)
CORS(app)

# --- 전역 변수 ---
yolo_model = None
midas_model = None
device = "cuda" if torch.cuda.is_available() else "cpu"
class_names = []

# --- 모델 경로 & 업로드 설정 ---
YOLO_MODEL_PATH = 'best.pt'
UPLOAD_FOLDER = os.path.join(os.getcwd(), 'uploads')
MAX_CONTENT_LENGTH = 16 * 1024 * 1024  # 16MB
app.config['UPLOAD_FOLDER'] = UPLOAD_FOLDER
app.config['MAX_CONTENT_LENGTH'] = MAX_CONTENT_LENGTH
os.makedirs(UPLOAD_FOLDER, exist_ok=True)

# --- 가구 표준 크기 데이터 ---
FURNITURE_STANDARDS = {
    '가구류_의자': {
        'standard_height': 85,
        'standard_width': 45,
        'standard_depth': 40,
        'height_range': (60, 120),
        'width_range': (30, 80),
        'disposal_fees': {
            '소형': 0,
            '중형': 2000,
            '대형': 4000
        }
    },
    '가구류_수납장': {
        'standard_heights': [80, 120, 180, 200],
        'standard_widths': [60, 80, 100, 120],
        'height_range': (50, 250),
        'width_range': (40, 150),
        'depth_ratio': 0.5,
        'disposal_fees': {
            '소형': 2000,
            '중형': 4000,
            '대형': 6000
        }
    }
}

# --- JSON 직렬화 헬퍼 ---
def to_serializable(obj):
    if isinstance(obj, np.ndarray):
        return obj.astype(float).tolist()
    elif isinstance(obj, (np.float32, np.float64)):
        return float(obj)
    elif isinstance(obj, torch.Tensor):
        return obj.detach().cpu().tolist()
    else:
        return obj

# --- YOLO 모델 로드 ---
def load_yolo_model():
    global yolo_model, class_names
    try:
        print(f"📦 YOLO 모델 로딩 중: {YOLO_MODEL_PATH}")
        yolo_model = YOLO(YOLO_MODEL_PATH)
        class_names = yolo_model.names if hasattr(yolo_model, 'names') else []
        print(f"✅ YOLO 모델 로드 완료! 클래스 수: {len(class_names)}")
        return True
    except Exception as e:
        print(f"❌ YOLO 모델 로드 실패: {e}")
        return False

# --- MiDaS 모델 로드 ---
def load_midas_model():
    global midas_model
    try:
        print("📦 MiDaS depth estimation 모델 로딩 중...")
        midas_model = torch.hub.load("intel-isl/MiDaS", "MiDaS_small")
        midas_model.to(device)
        midas_model.eval()
        print(f"✅ MiDaS 모델 로드 완료 (장치: {device})")
        return True
    except Exception as e:
        print(f"❌ MiDaS 모델 로드 실패: {e}")
        return False

# --- 폐기물 수수료 계산 ---
def get_disposal_fee(label, size_category):
    """가구별 폐기물 수수료 계산"""
    if label in FURNITURE_STANDARDS:
        fees = FURNITURE_STANDARDS[label].get('disposal_fees', {})
        return fees.get(size_category, 0)
    return 0

# --- 가구별 크기 추정 개선 함수 ---
def estimate_furniture_size(width_px, height_px, label, depth_cm, img_width):
    """가구별 크기 추정 로직"""
    
    focal_length_px = 1000
    aspect_ratio = width_px / height_px
    
    if label == '가구류_의자':
        standards = FURNITURE_STANDARDS['가구류_의자']
        
        if aspect_ratio < 0.7:
            estimated_height = 110
        elif aspect_ratio < 1.2:
            estimated_height = 85
        else:
            estimated_height = 75
        
        distance_adjusted = (estimated_height * focal_length_px) / height_px
        distance_adjusted = max(50, min(400, distance_adjusted))
        
        width_cm = (width_px * distance_adjusted) / focal_length_px
        height_cm = (height_px * distance_adjusted) / focal_length_px
        
        if not (standards['height_range'][0] <= height_cm <= standards['height_range'][1]):
            height_cm = estimated_height
            width_cm = height_cm * aspect_ratio
        
        depth_cm = width_cm * 0.85
        confidence = 0.8
        
    elif label == '가구류_수납장':
        standards = FURNITURE_STANDARDS['가구류_수납장']
        
        if aspect_ratio < 0.5:
            estimated_height = 180
        elif aspect_ratio < 1.0:
            estimated_height = 120
        else:
            estimated_height = 80
        
        distance_adjusted = (estimated_height * focal_length_px) / height_px
        distance_adjusted = max(50, min(500, distance_adjusted))
        
        width_cm = (width_px * distance_adjusted) / focal_length_px
        height_cm = (height_px * distance_adjusted) / focal_length_px
        
        height_cm = min(standards['standard_heights'], key=lambda x: abs(x - height_cm))
        width_cm = min(standards['standard_widths'], key=lambda x: abs(x - width_cm))
        
        depth_cm = width_cm * standards['depth_ratio']
        confidence = 0.85
        
    else:
        width_cm = (width_px * depth_cm) / focal_length_px
        height_cm = (height_px * depth_cm) / focal_length_px
        confidence = 0.5
        distance_adjusted = depth_cm
    
    return {
        'width_cm': round(width_cm, 1),
        'height_cm': round(height_cm, 1),
        'depth_cm': round(depth_cm, 1),
        'distance_cm': round(distance_adjusted, 1),
        'confidence': confidence
    }

# --- 깊이 맵 → 거리(cm) 변환 ---
def convert_depth_to_distance(depth_value, min_dist=100, max_dist=400):
    normalized = float(depth_value)
    distance = min_dist + normalized * (max_dist - min_dist)
    return distance

# --- 픽셀 → 실제 크기(cm) ---
def convert_pixels_to_cm(pixels, distance_cm, focal_px=1000):
    return pixels * distance_cm / focal_px

# --- 크기 분류 ---
def classify_size(w, h, d, label=None):
    volume = w * h * d
    
    if label and label in ['가구류_의자', '가구류_수납장']:
        if volume > 2000000:
            return "대형"
        elif volume > 50000:
            return "중형"
        else:
            return "소형"
    else:
        if volume > 125000:
            return "대형"
        elif volume > 8000:
            return "중형"
        else:
            return "소형"

# --- 가구 처리 제안 ---
def get_furniture_suggestions(label, size_info):
    """가구별 처리 방법 제안"""
    suggestions = []
    size_category = size_info.get('size_category', '소형')
    disposal_fee = get_disposal_fee(label, size_category)
    
    if label == '가구류_의자':
        suggestions.append("🪑 의자 처리 방법:")
        
        if size_category == '소형':
            suggestions.append("소형 의자는 분해 후 재질별 분리배출 가능합니다.")
            suggestions.append("목재와 금속 부분을 분리하여 배출하세요.")
            suggestions.append("💰 처리 비용: 무료 (분해 후 일반쓰레기)")
        else:
            suggestions.append("대형폐기물로 신고 후 배출하세요.")
            suggestions.append("관할 구청이나 동주민센터에 신고하세요.")
            suggestions.append(f"💰 처리 비용: {disposal_fee:,}원")
            suggestions.append("수거 스티커를 구매하여 부착 후 지정일에 배출하세요.")
        
    elif label == '가구류_수납장':
        suggestions.append("🗄️ 수납장 처리 방법:")
        suggestions.append("대형폐기물로 분류됩니다.")
        suggestions.append("관할 구청이나 동주민센터에 신고하세요.")
        suggestions.append(f"💰 처리 비용: {disposal_fee:,}원")
        suggestions.append("수거 스티커를 구매하여 부착 후 지정일에 배출하세요.")
        
        if size_info.get('width_cm', 0) > 100 or size_category == '대형':
            suggestions.append("⚠️ 큰 수납장은 해체 후 배출을 권장합니다.")
            suggestions.append("해체 시 여러 조각으로 나누면 비용을 절약할 수 있습니다.")
    else:
        suggestions.append("🗑️ 일반 쓰레기로 분류됩니다.")
        suggestions.append("일반 쓰레기통에 배출하세요.")
    
    return suggestions

# --- 폐기물 분석/추천 (기존) ---
def get_suggestions(category, recyclable):
    suggestions = []
    if recyclable:
        suggestions.append("♻️ 재활용 가능한 품목입니다.")
        suggestions.append("적절한 재활용 분리수거함에 배출하세요.")
    else:
        suggestions.append("🗑️ 일반 쓰레기로 분류됩니다.")
        suggestions.append("일반 쓰레기통에 배출하세요.")
    if 'bottle' in category.lower():
        suggestions.append("병은 깨끗이 씻어서 배출하세요.")
    elif 'electronic' in category.lower():
        suggestions.append("전자제품은 전용 수거함이나 지정된 장소에 배출하세요.")
    elif 'organic' in category.lower():
        suggestions.append("음식물 쓰레기는 물기를 제거하고 배출하세요.")
    return suggestions

# --- Flask API ---
@app.route("/analyze", methods=["POST"])
def analyze_image():
    print("🔍 AI 분석 요청 받음")
    
    if yolo_model is None:
        print("❌ YOLO 모델이 로드되지 않음")
        return jsonify({'success': False, 'error': 'YOLO 모델이 로드되지 않았습니다'}), 500
    
    if 'image' not in request.files:
        print("❌ 이미지 파일이 없음")
        return jsonify({'success': False, 'error': '이미지 파일이 없습니다'}), 400

    file = request.files['image']
    if file.filename == '':
        print("❌ 파일이 선택되지 않음")
        return jsonify({'success': False, 'error': '파일이 선택되지 않았습니다'}), 400

    filename = f"{datetime.now().strftime('%Y%m%d_%H%M%S')}_{file.filename}"
    filepath = os.path.join(app.config['UPLOAD_FOLDER'], filename)
    file.save(filepath)
    print(f"📁 이미지 저장됨: {filepath}")

    start_time = datetime.now()

    try:
        # 이미지 로드
        img = Image.open(filepath).convert("RGB")
        img_np = np.array(img)

        # YOLO 감지
        results = yolo_model(img)
        detection = results[0]
        detections = []

        # MiDaS depth 추론
        depth_map = None
        depth_map_norm = None
        if midas_model is not None:
            try:
                # PIL Image를 numpy 배열로 변환 후 MiDaS transform 적용
                img_array = np.array(img)
                transform = torch.hub.load("intel-isl/MiDaS", "transforms").small_transform
                input_tensor = transform(img_array).to(device)
                
                # 입력 차원 확인 및 수정
                if input_tensor.dim() == 5:
                    input_tensor = input_tensor.squeeze(0)  # 첫 번째 차원 제거
                if input_tensor.dim() == 4:
                    input_tensor = input_tensor.squeeze(0)  # 배치 차원 제거
                
                print(f"🔍 MiDaS 입력 차원: {input_tensor.shape}")
                
                with torch.no_grad():
                    prediction = midas_model(input_tensor.unsqueeze(0))
                    prediction = torch.nn.functional.interpolate(
                        prediction.unsqueeze(1),
                        size=img_np.shape[:2],
                        mode="bicubic",
                        align_corners=False
                    ).squeeze()
                depth_map = prediction.cpu().numpy()
                
                # 깊이 맵 후처리
                depth_map_smooth = cv2.GaussianBlur(depth_map, (5, 5), 0)
                depth_map_norm = (depth_map_smooth - depth_map_smooth.min()) / (depth_map_smooth.max() - depth_map_smooth.min())
                print("✅ 깊이 추정 성공")
            except Exception as e:
                print(f"깊이 추정 오류: {e}")
                print("깊이 추정을 건너뛰고 기본값을 사용합니다.")
                depth_map = None
                depth_map_norm = None

        # YOLO 결과 처리
        for i, box in enumerate(detection.boxes):
            x1, y1, x2, y2 = box.xyxy[0].tolist()
            conf = float(box.conf[0])
            cls = int(box.cls[0])
            label = class_names[cls] if cls < len(class_names) else "unknown"

            width_px = x2 - x1
            height_px = y2 - y1

            # 깊이 추정
            depth_cm = 150  # 기본값
            if depth_map_norm is not None:
                x1_i, y1_i, x2_i, y2_i = map(int, [x1, y1, x2, y2])
                object_depth = depth_map_norm[y1_i:y2_i, x1_i:x2_i]
                
                # 중앙 영역의 깊이 사용
                h, w = object_depth.shape
                if h > 4 and w > 4:
                    center_region = object_depth[h//4:3*h//4, w//4:3*w//4]
                    depth_cm = convert_depth_to_distance(float(np.median(center_region)))

            # 가구별 크기 추정 적용
            if label in ['가구류_의자', '가구류_수납장']:
                size_result = estimate_furniture_size(width_px, height_px, label, depth_cm, img_np.shape[1])
                width_cm = size_result['width_cm']
                height_cm = size_result['height_cm'] 
                thickness_cm = size_result['depth_cm']
                depth_cm = size_result['distance_cm']
                
                # 가구용 크기 분류
                size_category = classify_size(width_cm, height_cm, thickness_cm, label)
                
                # 폐기물 수수료 계산
                disposal_fee = get_disposal_fee(label, size_category)
                
                # 가구용 제안
                suggestions = get_furniture_suggestions(label, {'size_category': size_category, 'width_cm': width_cm})
                recyclable = False
                
            else:
                # 기존 방식 유지 (가구가 아닌 경우)
                thickness_cm = 5
                if depth_map_norm is not None and 'object_depth' in locals() and object_depth.size > 0:
                    thickness_cm = convert_depth_to_distance(float(np.max(object_depth)-np.min(object_depth)))
                
                width_cm = convert_pixels_to_cm(width_px, depth_cm)
                height_cm = convert_pixels_to_cm(height_px, depth_cm)
                size_category = classify_size(width_cm, height_cm, thickness_cm, label)
                
                recyclable = label.lower() in ["plastic_bottle","glass_bottle","can","paper","cardboard"]
                suggestions = get_suggestions(label, recyclable)
                disposal_fee = 0  # 가구가 아닌 경우 처리비용 0원

            detections.append({
                "label": label,
                "confidence": conf,
                "bbox": [x1, y1, x2, y2],
                "size": {
                    "width_px": width_px,
                    "height_px": height_px,
                    "width_cm": round(width_cm,1),
                    "height_cm": round(height_cm,1),
                    "thickness_cm": round(thickness_cm,1),
                    "distance_cm": round(depth_cm,1),
                    "size_category": size_category
                },
                "disposal_info": {
                    "fee": disposal_fee,
                    "fee_formatted": f"{disposal_fee:,}원" if disposal_fee > 0 else "무료"
                },
                "recyclable": recyclable,
                "suggestions": suggestions
            })

        response = {
            "results": detections,
            "image_info": {"width": img_np.shape[1], "height": img_np.shape[0]},
            "depth_available": depth_map is not None,
            "processing_time": round((datetime.now()-start_time).total_seconds(),2)
        }

        print(f"✅ 분석 완료: {len(detections)}개 객체 감지, 처리시간: {response['processing_time']}초")
        return jsonify(response)
        
    except Exception as e:
        print(f"처리 중 오류: {e}")
        return jsonify({'success': False, 'error': f'처리 중 오류 발생: {str(e)}'}), 500

# --- 서버 실행 ---
if __name__ == "__main__":
    print("🤖 YOLO + MiDaS AI 서버 시작 중...")
    if load_yolo_model() and load_midas_model():
        print("📡 서버 주소: http://localhost:8000")
        app.run(host="0.0.0.0", port=8000, debug=True)