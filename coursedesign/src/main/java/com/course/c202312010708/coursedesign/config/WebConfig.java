package com.course.c202312010708.coursedesign.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 方案1：如果图片已移动到 static/avatars/（推荐）
        // 前端访问 URL：http://127.0.0.1:8080/avatars/王技术.jpg
        registry.addResourceHandler("/avatars/**") // 前端访问路径前缀
                .addResourceLocations("classpath:/static/avatars/"); // 后端实际路径（classpath 对应 resources 目录）

        // 方案2：如果坚持用原路径 img/static/avatars/（不推荐，仅兼容）
        // 前端访问 URL：http://127.0.0.1:8080/avatars/王技术.jpg（和方案1前端URL一致，无需改前端）
        // registry.addResourceHandler("/avatars/**")
        //         .addResourceLocations("classpath:/img/static/avatars/");

        // 补充：如果后续有其他静态资源（如职业匹配的学习资料），可一起配置（之前的文件下载也能用）
        registry.addResourceHandler("/upload/**")
                .addResourceLocations("file:D:/upload/"); // 本地磁盘路径（文件上传的资料）
    }
}