package com.astronity.pos.auth.dto;

public record LoginResponse (
        String username, String token
) {

}
