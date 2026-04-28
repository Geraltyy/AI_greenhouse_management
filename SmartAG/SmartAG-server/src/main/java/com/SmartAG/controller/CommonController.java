package com.SmartAG.controller;

import com.SmartAG.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

@RestController
@RequestMapping("/api/common")
@Tag(name = "通用接口")
@Slf4j
public class CommonController {

    // 本地存储路径，实际部署需修改
    private static final String UPLOAD_DIR = "D:/codes/graduation_project/images/";

    @PostMapping("/upload")
    @Operation(summary = "文件上传")
    public Result<String> upload(MultipartFile file) {
        log.info("文件上传：{}", file.getOriginalFilename());

        try {
            // 检查目录是否存在
            File dir = new File(UPLOAD_DIR);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            String newFileName = UUID.randomUUID().toString() + extension;

            // 保存文件
            file.transferTo(new File(UPLOAD_DIR + newFileName));

            // 返回访问路径 (需配合 WebMvcConfig 资源映射)
            // 假设映射为 /images/** -> D:/codes/graduation_project/images/
            // 完整URL由前端拼接或后端返回完整URL (这里返回相对路径)
            return Result.success("/images/" + newFileName);

        } catch (IOException e) {
            log.error("文件上传失败", e);
            return Result.error("文件上传失败");
        }
    }
}

