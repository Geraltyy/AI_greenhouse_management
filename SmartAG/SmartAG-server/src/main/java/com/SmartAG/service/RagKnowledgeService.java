package com.SmartAG.service;

import com.SmartAG.vo.RagSearchResultVO;

public interface RagKnowledgeService {

    RagSearchResultVO search(String query, String category, Integer topK);
}
