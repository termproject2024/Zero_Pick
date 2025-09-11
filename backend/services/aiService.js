const axios = require('axios');
const FormData = require('form-data');
const fs = require('fs');
const util = require('util'); // 👈 추가

class AIService {
  constructor() {
    this.aiServerUrl = process.env.AI_SERVER_URL || 'http://localhost:8000';
    this.timeout = 30000; // 30초 타임아웃
  }

  /**
   * 이미지를 AI 서버로 전송하여 분석
   * @param {string} imagePath - 분석할 이미지 파일 경로
   * @param {string} analysisType - 분석 타입 (waste_classification 등)
   */
  async analyzeImage(imagePath, analysisType = 'waste_classification') {
    try {
      console.log(`🔍 AI 분석 시작: ${imagePath}`);
      
      if (!fs.existsSync(imagePath)) {
        throw new Error(`이미지 파일을 찾을 수 없습니다: ${imagePath}`);
      }

      const formData = new FormData();
      formData.append('image', fs.createReadStream(imagePath));
      formData.append('analysis_type', analysisType);

      console.log(`🤖 AI 서버로 요청 전송: ${this.aiServerUrl}/analyze`);

      const response = await axios.post(
        `${this.aiServerUrl}/analyze`,
        formData,
        {
          headers: formData.getHeaders(),
          timeout: this.timeout,
        }
      );

      console.log(`✅ AI 서버 응답 받음: ${response.status}`);
      console.log("📊 AI 분석 결과:");
      console.log(JSON.stringify(response.data, null, 2));

      // AI 서버 응답을 안드로이드 앱이 기대하는 구조로 변환
      return this.transformAiResponse(response.data);

    } catch (error) {
      console.error('❌ AI 분석 실패:', error.message);
      console.error('❌ 오류 상세:', error);

      // 서버 연결 불가 시 기본값 반환
      if (error.code === 'ECONNREFUSED' || error.code === 'ETIMEDOUT') {
        console.warn('⚠️ AI 서버 연결 실패, 기본값 반환');
        console.warn(`⚠️ AI 서버 URL: ${this.aiServerUrl}`);
        return this.getDefaultAnalysisResult();
      }

      throw error;
    }
  }

  async checkConnection() {
    try {
      const response = await axios.get(`${this.aiServerUrl}/health`, { timeout: 5000 });
      return response.status === 200;
    } catch (error) {
      console.warn('⚠️ AI 서버 연결 확인 실패:', error.message);
      return false;
    }
  }

  /**
   * AI 서버 응답을 안드로이드 앱이 기대하는 구조로 변환
   * @param {Object} aiResponse - AI 서버에서 받은 원본 응답
   */
  transformAiResponse(aiResponse) {
    try {
      console.log('🔄 AI 응답 구조 변환 시작');
      
      // AI 서버 응답 구조에 따라 변환
      if (aiResponse.results && aiResponse.results.length > 0) {
        // 새로운 AI 서버 응답 구조 (DetectionResult 배열)
        const firstResult = aiResponse.results[0];
        
        return {
          success: true,
          error: null,
          analysis: {
            category: firstResult.label || 'unknown',
            confidence: firstResult.confidence || 0,
            recyclable: firstResult.recyclable || false,
            description: firstResult.disposal_info ? 
              `처리비용: ${firstResult.disposal_info.fee_formatted}` : 
              'AI 분석 완료',
            suggestions: firstResult.suggestions || ['수동으로 분류해주세요.'],
            model_type: 'PyTorch',
            processing_time: aiResponse.processing_time || 0
          },
          fallback: false
        };
      } else if (aiResponse.analysis) {
        // 기존 AI 서버 응답 구조
        return {
          success: true,
          error: null,
          analysis: {
            category: aiResponse.analysis.category || 'unknown',
            confidence: aiResponse.analysis.confidence || 0,
            recyclable: aiResponse.analysis.recyclable || false,
            description: aiResponse.analysis.description || 'AI 분석 완료',
            suggestions: aiResponse.analysis.suggestions || ['수동으로 분류해주세요.'],
            model_type: aiResponse.analysis.model_type || 'PyTorch',
            processing_time: aiResponse.analysis.processing_time || 0
          },
          fallback: false
        };
      } else {
        // 예상하지 못한 응답 구조
        console.warn('⚠️ 예상하지 못한 AI 서버 응답 구조:', aiResponse);
        return this.getDefaultAnalysisResult();
      }
    } catch (error) {
      console.error('❌ AI 응답 변환 실패:', error);
      return this.getDefaultAnalysisResult();
    }
  }

  getDefaultAnalysisResult() {
    return {
      success: false,
      error: 'AI 서버 연결 실패',
      analysis: {
        category: 'unknown',
        confidence: 0,
        recyclable: false,
        description: 'AI 분석을 수행할 수 없습니다.',
        suggestions: ['수동으로 분류해주세요.'],
        model_type: 'PyTorch',
        processing_time: 0
      },
      fallback: true
    };
  }
}

module.exports = new AIService();
