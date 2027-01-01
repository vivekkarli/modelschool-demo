package com.demo.modelschool.account.internal.controller;

import com.demo.modelschool.account.internal.dto.LinkAccountRequest;
import com.demo.modelschool.account.internal.dto.VerifyAccountRequest;
import com.demo.modelschool.account.internal.service.AccountLinkService;
import com.demo.modelschool.common.AccountContactInfo;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Hidden
@RestController
@RequestMapping("/internal/accounts")
@RequiredArgsConstructor
public class InternalAccountController {

    private final AccountLinkService accountLinkService;

    @PostMapping(value = "/verify", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public AccountContactInfo verify(@Valid @RequestBody VerifyAccountRequest request) {
        return accountLinkService.verify(request);
    }

    @PutMapping(value = "/link", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> link(@Valid @RequestBody LinkAccountRequest request) {
        accountLinkService.link(request);
        return ResponseEntity.noContent().build();
    }
}
