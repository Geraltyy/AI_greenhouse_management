package com.SmartAG.service.impl;

import com.SmartAG.mapper.GreenhouseMapper;
import com.SmartAG.service.GreenhouseService;
import com.SmartAG.vo.GreenhouseVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GreenhouseServiceImpl implements GreenhouseService {

    @Autowired
    GreenhouseMapper greenhouseMapper;

    @Override
    public List<GreenhouseVO> getAllGreenhouse() {
        return greenhouseMapper.getGreenhouseList();
    }
}

