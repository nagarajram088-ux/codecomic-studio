package com.codecomic.dto;

public record ApiError(ErrorBody error) {
    public record ErrorBody(String code, String message, Object details) {}

    public static ApiError of(String code, String message, Object details) {
        return new ApiError(new ErrorBody(code, message, details));
    }
}
