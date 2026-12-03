package com.hutech.matching.exception;

/** Ném ra khi findById(...) không tìm thấy bản ghi -> trả về trang lỗi 404 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
