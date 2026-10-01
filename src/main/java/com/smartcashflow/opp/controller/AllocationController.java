package com.smartcashflow.opp.controller;

import com.smartcashflow.opp.model.AllocationDeficit;
import com.smartcashflow.opp.model.AllocationRule;
import com.smartcashflow.opp.repository.AllocationDeficitRepository;
import com.smartcashflow.opp.repository.AllocationRuleRepository;
import com.smartcashflow.opp.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/allocations")
@RequiredArgsConstructor
public class AllocationController {

    private final AllocationRuleRepository allocationRuleRepository;
    private final AllocationDeficitRepository allocationDeficitRepository;
    private final UserService userService;

    // Buat rule alokasi baru
    @PostMapping("/rules")
    public ResponseEntity<?> createRule(@RequestBody AllocationRule rule) {
        boolean hasPercent = rule.getPersentase() != null;
        boolean hasFixed = rule.getFixedNominal() != null;

        // Harus mengisi tepat salah satu: persentase atau fixed_nominal
        if (hasPercent == hasFixed) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Isi tepat salah satu: persentase atau fixedNominal"));
        }
        if (hasPercent && (rule.getPersentase().compareTo(BigDecimal.ZERO) <= 0
                || rule.getPersentase().compareTo(BigDecimal.valueOf(100)) > 0)) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "persentase harus > 0 dan <= 100"));
        }
        if (hasFixed && rule.getFixedNominal().compareTo(BigDecimal.ZERO) <= 0) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "fixedNominal harus lebih dari 0"));
        }
        if (rule.getUser() == null || rule.getUser().getUserId() == null
                || userService.findById(rule.getUser().getUserId()).isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "user tidak ditemukan"));
        }
        return ResponseEntity.ok(allocationRuleRepository.save(rule));
    }

    // Ambil semua rules milik user
    @GetMapping("/rules/user/{userId}")
    public ResponseEntity<List<AllocationRule>> getRulesByUser(@PathVariable UUID userId) {
        return userService.findById(userId)
                .map(user -> ResponseEntity.ok(
                        allocationRuleRepository
                                .findByUserAndParentRuleIsNullAndIsActiveTrueOrderByUrutanAsc(user)))
                .orElse(ResponseEntity.notFound().build());
    }

    // Ambil semua deficit yang belum resolved
    @GetMapping("/deficits/user/{userId}")
    public ResponseEntity<List<AllocationDeficit>> getUnresolvedDeficits(
            @PathVariable UUID userId) {
        return userService.findById(userId)
                .map(user -> ResponseEntity.ok(
                        allocationDeficitRepository.findByUserAndStatus(
                                user, AllocationDeficit.StatusDeficit.UNRESOLVED)))
                .orElse(ResponseEntity.notFound().build());
    }

    // Tandai deficit sebagai resolved
    @PatchMapping("/deficits/{deficitId}/resolve")
    public ResponseEntity<AllocationDeficit> resolveDeficit(@PathVariable UUID deficitId) {
        return allocationDeficitRepository.findById(deficitId)
                .map(deficit -> {
                    deficit.setStatus(AllocationDeficit.StatusDeficit.RESOLVED);
                    return ResponseEntity.ok(allocationDeficitRepository.save(deficit));
                })
                .orElse(ResponseEntity.notFound().build());
    }
}