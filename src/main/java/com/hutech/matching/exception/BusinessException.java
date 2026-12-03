package com.hutech.matching.exception;

/** Vi phạm quy tắc nghiệp vụ (chưa đủ 18 tuổi, email trùng, xóa mục tiêu đang dùng...) */
public class BusinessException extends RuntimeException {
    private final String field;

    public BusinessException(String message) {
        this(null, message);
    }

    public BusinessException(String field, String message) {
        super(message);
        this.field = field;
    }

    /** Tên trường trên form bị lỗi (có thể null) */
    public String getField() { return field; }
}
