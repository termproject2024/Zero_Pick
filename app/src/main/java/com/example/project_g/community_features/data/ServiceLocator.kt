package com.example.project_g.community_features.data

object ServiceLocator {
    // 간단한 싱글톤 레포
    val communityRepository: CommunityRepository by lazy { FakeCommunityRepository() }
}
