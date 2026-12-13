package com.smartcashflow.opp.service;

import com.smartcashflow.opp.model.*;
import com.smartcashflow.opp.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AllocationEngineService {

    private final AllocationRuleRepository allocationRuleRepository;
    private final AllocationHistoryRepository allocationHistoryRepository;
    private final AllocationDeficitRepository allocationDeficitRepository;
    private final WalletRepository walletRepository;

    @Transactional
    public void executeAllocation(User user, Transaction incomingTransaction) {
        BigDecimal sisaSaldo = incomingTransaction.getNominal();

        // Ambil semua root rules milik user, diurutkan berdasarkan urutan ASC
        List<AllocationRule> rootRules = allocationRuleRepository
                .findByUserAndParentRuleIsNullAndIsActiveTrueOrderByUrutanAsc(user);

        // PASS 1: Eksekusi fixed_nominal dulu (sesuai SRS F-03.1)
        for (AllocationRule rule : rootRules) {
            if (rule.getFixedNominal() != null) {
                sisaSaldo = processRule(user, rule, incomingTransaction, sisaSaldo);
            }
        }

        // PASS 2: Eksekusi persentase dari sisa saldo
        for (AllocationRule rule : rootRules) {
            if (rule.getPersentase() != null) {
                sisaSaldo = processRule(user, rule, incomingTransaction, sisaSaldo);
            }
        }

        // Sisa residu → masuk default wallet user (sesuai SRS F-03.2)
        if (sisaSaldo.compareTo(BigDecimal.ZERO) > 0) {
            Wallet defaultWallet = user.getDefaultWallet();
            // Without an active main wallet the residue had nowhere to go and used to vanish:
            // the income was recorded in full while only part of it reached any wallet.
            // Rejecting it rolls back the whole income (this runs in the caller's transaction).
            if (defaultWallet == null || !Boolean.TRUE.equals(defaultWallet.getIsActive())) {
                throw new IllegalArgumentException(
                        "Pilih dompet utama yang aktif dulu: sisa pemasukan sebesar "
                                + sisaSaldo.stripTrailingZeros().toPlainString()
                                + " setelah alokasi belum punya dompet tujuan");
            }
            defaultWallet.setSaldo(defaultWallet.getSaldo().add(sisaSaldo));
            walletRepository.save(defaultWallet);
        }
    }

    private BigDecimal processRule(User user, AllocationRule rule,
                                   Transaction transaction, BigDecimal sisaSaldo) {
        BigDecimal nominalUntukRule;

        if (rule.getFixedNominal() != null) {
            nominalUntukRule = rule.getFixedNominal();
        } else {
            // Hitung dari persentase
            nominalUntukRule = sisaSaldo
                    .multiply(rule.getPersentase())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.FLOOR);
        }

        // Cek apakah saldo cukup (sesuai SRS F-03.1 — tidak ada alokasi parsial)
        if (sisaSaldo.compareTo(nominalUntukRule) < 0) {
            // Catat deficit, skip rule ini
            catatDeficit(user, rule, transaction, nominalUntukRule, sisaSaldo);
            return sisaSaldo; // saldo tidak berkurang
        }

        // Saldo cukup — eksekusi alokasi
        sisaSaldo = sisaSaldo.subtract(nominalUntukRule);

        // Tambahkan ke saldo wallet tujuan
        if (rule.getWallet() != null) {
            Wallet wallet = rule.getWallet();
            wallet.setSaldo(wallet.getSaldo().add(nominalUntukRule));
            walletRepository.save(wallet);
        }

        // Simpan ke Allocation History (Immutable Ledger)
        simpanHistory(rule, transaction, nominalUntukRule);

        // Rekursi: proses child rules jika ada
        List<AllocationRule> childRules = allocationRuleRepository
                .findByParentRuleAndIsActiveTrueOrderByUrutanAsc(rule);

        if (!childRules.isEmpty()) {
            BigDecimal sisaUntukChild = nominalUntukRule;

            // PASS 1 child: fixed_nominal dulu
            for (AllocationRule child : childRules) {
                if (child.getFixedNominal() != null) {
                    sisaUntukChild = processRule(user, child, transaction, sisaUntukChild);
                }
            }
            // PASS 2 child: persentase
            for (AllocationRule child : childRules) {
                if (child.getPersentase() != null) {
                    sisaUntukChild = processRule(user, child, transaction, sisaUntukChild);
                }
            }
        }

        return sisaSaldo;
    }

    private void simpanHistory(AllocationRule rule, Transaction transaction,
                               BigDecimal nominalDialokasikan) {
        AllocationHistory history = new AllocationHistory();
        history.setTransaction(transaction);
        history.setRule(rule);
        history.setNamaPosSnapshot(rule.getNamaPos());       // snapshot nama
        history.setPersentaseSnapshot(rule.getPersentase()); // snapshot persentase
        history.setNominalDialokasikan(nominalDialokasikan);
        history.setWallet(rule.getWallet());
        history.setExecutedAt(LocalDateTime.now());
        allocationHistoryRepository.save(history);
    }

    private void catatDeficit(User user, AllocationRule rule, Transaction transaction,
                              BigDecimal dibutuhkan, BigDecimal tersedia) {
        AllocationDeficit deficit = new AllocationDeficit();
        deficit.setUser(user);
        deficit.setRule(rule);
        deficit.setTransaction(transaction);
        deficit.setNominalDibutuhkan(dibutuhkan);
        deficit.setSaldoTersedia(tersedia);
        deficit.setSelisih(dibutuhkan.subtract(tersedia));
        deficit.setStatus(AllocationDeficit.StatusDeficit.UNRESOLVED);
        allocationDeficitRepository.save(deficit);
    }
}