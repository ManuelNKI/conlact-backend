package com.conlact.conlact_backend.service;

import com.conlact.conlact_backend.dto.order.BankSettingsDto;
import com.conlact.conlact_backend.entity.CommerceSetting;
import com.conlact.conlact_backend.exception.BadRequestException;
import com.conlact.conlact_backend.repository.CommerceSettingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class BankSettingsService {

    static final String SETTING_ID = "bank";
    static final String BANK_NAME = "Banco Pichincha";
    static final List<String> ACCOUNT_TYPES = List.of("Cuenta corriente", "Cuenta de ahorros");

    static final BankSettingsDto EXAMPLE = new BankSettingsDto(
            BANK_NAME, "Cuenta corriente", "CONLAC-T · cuenta de ejemplo", "0000000000", "0000000000000", true);

    private final CommerceSettingRepository repository;

    @Transactional(readOnly = true)
    public BankSettingsDto get() {
        return repository.findById(SETTING_ID).map(this::toDto).orElse(EXAMPLE);
    }

    @Transactional
    public BankSettingsDto save(String type, String holder, String account, String identification) {
        if (type == null || !ACCOUNT_TYPES.contains(type)
                || holder == null || holder.trim().length() < 3 || holder.length() > 150
                || account == null || !account.matches("\\d{6,20}") || account.matches("0+")
                || identification == null || !identification.matches("(\\d{10}|\\d{13})") || identification.matches("0+")) {
            throw new BadRequestException(
                    "Completa el titular (3–150 caracteres), cuenta (6–20 dígitos), tipo y cédula/RUC (10 o 13 dígitos) reales.");
        }
        Map<String, Object> content = new LinkedHashMap<>();
        content.put("banco", BANK_NAME);
        content.put("tipo", type);
        content.put("titular", holder.trim());
        content.put("cuenta", account);
        content.put("identificacion", identification);
        content.put("ejemplo", false);

        CommerceSetting setting = repository.findById(SETTING_ID)
                .orElseGet(() -> CommerceSetting.builder().id(SETTING_ID).build());
        setting.setContentJson(content);
        return toDto(repository.save(setting));
    }

    private BankSettingsDto toDto(CommerceSetting setting) {
        Map<String, Object> c = setting.getContentJson();
        return new BankSettingsDto(
                String.valueOf(c.getOrDefault("banco", BANK_NAME)),
                String.valueOf(c.getOrDefault("tipo", "")),
                String.valueOf(c.getOrDefault("titular", "")),
                String.valueOf(c.getOrDefault("cuenta", "")),
                String.valueOf(c.getOrDefault("identificacion", "")),
                Boolean.TRUE.equals(c.get("ejemplo")));
    }
}
