package com.hutech.matching.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Bắt lỗi tập trung cho mọi Controller, hiển thị trang error.html */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleNotFound(ResourceNotFoundException ex, Model model) {
        model.addAttribute("status", 404);
        model.addAttribute("message", ex.getMessage());
        return "error";
    }

    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String handleBusiness(BusinessException ex, Model model) {
        model.addAttribute("status", 409);
        model.addAttribute("message", ex.getMessage());
        return "error";
    }

    // Lỗi ràng buộc ở tầng CSDL (khóa ngoại, UNIQUE) lọt qua Service
    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String handleIntegrity(DataIntegrityViolationException ex, Model model) {
        model.addAttribute("status", 409);
        model.addAttribute("message", "Vi phạm ràng buộc dữ liệu (khóa ngoại / UNIQUE) trong MySQL.");
        return "error";
    }
}
