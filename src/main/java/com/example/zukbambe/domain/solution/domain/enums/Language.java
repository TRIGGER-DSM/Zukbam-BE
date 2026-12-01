package com.example.zukbambe.domain.solution.domain.enums;

import com.example.zukbambe.global.judge.enums.JudgeLanguage;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

@Getter
@AllArgsConstructor
public enum Language {
    C99("C99", JudgeLanguage.C99),
    CPP17("C++17", JudgeLanguage.CPP17),
    JAVA("Java", JudgeLanguage.JAVA),
    PYTHON("Python", JudgeLanguage.PYTHON),
    JAVASCRIPT("JavaScript", JudgeLanguage.JAVASCRIPT),
    ASSEMBLY("Assembly (NASM x64)", JudgeLanguage.ASSEMBLY),
    TEXT("Text", JudgeLanguage.TEXT);

    @JsonValue
    private final String displayName;
    private final JudgeLanguage judgeLanguage;

    // 쿼리 파라미터로 받을 때는 CPP17 같은 이름과 응답에 나가는 C++17 같은 표시 이름을 모두 받는다
    public static Language fromValue(String value) {
        String trimmed = value.trim();
        return Arrays.stream(values())
            .filter(language -> language.name().equalsIgnoreCase(trimmed) || language.displayName.equalsIgnoreCase(trimmed))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("지원하지 않는 언어입니다: " + value));
    }
}
