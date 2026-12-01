package com.example.zukbambe.global.config;

import com.example.zukbambe.domain.solution.domain.enums.Language;
import org.springframework.context.annotation.Configuration;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    // 응답의 언어는 C++17 같은 표시 이름으로 나가므로, 그 값을 그대로 쿼리 파라미터로 다시 보내도 받을 수 있게 한다
    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(String.class, Language.class, Language::fromValue);
    }
}
