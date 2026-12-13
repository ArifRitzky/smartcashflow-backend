package com.smartcashflow.opp.service;

import com.smartcashflow.opp.model.*;
import com.smartcashflow.opp.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AllocationEngineServiceTest {

    @Mock AllocationRuleRepository ruleRepository;
    @Mock AllocationHistoryRepository historyRepository;
    @Mock AllocationDeficitRepository deficitRepository;
    @Mock WalletRepository walletRepository;

    AllocationEngineService engine;
    User user;
    Wallet defaultWallet;
    Wallet targetWallet;

    @BeforeEach
    void setUp() {
        engine = new AllocationEngineService(
                ruleRepository, historyRepository, deficitRepository, walletRepository);

        defaultWallet = new Wallet();
        defaultWallet.setNamaWallet("Utama");

        targetWallet = new Wallet();
        targetWallet.setNamaWallet("Tabungan");

        user = new User();
        user.setDefaultWallet(defaultWallet);
    }

    private Transaction income(String nominal) {
        Transaction t = new Transaction();
        t.setUser(user);
        t.setTipe(Transaction.TipeTransaksi.INCOME);
        t.setNominal(new BigDecimal(nominal));
        return t;
    }

    private AllocationRule fixedRule(String nominal) {
        AllocationRule r = new AllocationRule();
        r.setUser(user);
        r.setNamaPos("Tabungan");
        r.setFixedNominal(new BigDecimal(nominal));
        r.setWallet(targetWallet);
        return r;
    }

    private AllocationRule percentRule(String persen) {
        AllocationRule r = new AllocationRule();
        r.setUser(user);
        r.setNamaPos("Tabungan");
        r.setPersentase(new BigDecimal(persen));
        r.setWallet(targetWallet);
        return r;
    }

    private void assertSaldo(String expected, Wallet wallet) {
        assertEquals(0, new BigDecimal(expected).compareTo(wallet.getSaldo()),
                "Saldo " + wallet.getNamaWallet() + " seharusnya " + expected + " tapi " + wallet.getSaldo());
    }

    @Test
    void fixedRule_allocatesFixedAmount_andResidueGoesToDefaultWallet() {
        when(ruleRepository.findByUserAndParentRuleIsNullAndIsActiveTrueOrderByUrutanAsc(user))
                .thenReturn(List.of(fixedRule("200000")));

        engine.executeAllocation(user, income("1000000"));

        assertSaldo("200000", targetWallet);
        assertSaldo("800000", defaultWallet);
        verify(historyRepository, times(1)).save(any(AllocationHistory.class));
        verify(deficitRepository, never()).save(any());
    }

    @Test
    void percentageRule_allocatesPercentageOfIncome() {
        when(ruleRepository.findByUserAndParentRuleIsNullAndIsActiveTrueOrderByUrutanAsc(user))
                .thenReturn(List.of(percentRule("30")));

        engine.executeAllocation(user, income("1000000"));

        assertSaldo("300000", targetWallet);
        assertSaldo("700000", defaultWallet);
    }

    @Test
    void fixedRuleLargerThanIncome_recordsDeficit_andDoesNotAllocatePartially() {
        when(ruleRepository.findByUserAndParentRuleIsNullAndIsActiveTrueOrderByUrutanAsc(user))
                .thenReturn(List.of(fixedRule("1500000")));

        engine.executeAllocation(user, income("1000000"));

        ArgumentCaptor<AllocationDeficit> captor = ArgumentCaptor.forClass(AllocationDeficit.class);
        verify(deficitRepository).save(captor.capture());
        AllocationDeficit deficit = captor.getValue();
        assertEquals(AllocationDeficit.StatusDeficit.UNRESOLVED, deficit.getStatus());
        assertEquals(0, new BigDecimal("500000").compareTo(deficit.getSelisih()));

        assertSaldo("0", targetWallet);            // no partial allocation
        assertSaldo("1000000", defaultWallet);     // everything stays as residue
        verify(historyRepository, never()).save(any());
    }

    @Test
    void noRules_wholeIncomeGoesToDefaultWallet() {
        when(ruleRepository.findByUserAndParentRuleIsNullAndIsActiveTrueOrderByUrutanAsc(user))
                .thenReturn(List.of());

        engine.executeAllocation(user, income("500000"));

        assertSaldo("500000", defaultWallet);
    }

    @Test
    void residueWithoutDefaultWallet_isRejected() {
        user.setDefaultWallet(null);
        when(ruleRepository.findByUserAndParentRuleIsNullAndIsActiveTrueOrderByUrutanAsc(user))
                .thenReturn(List.of());

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> engine.executeAllocation(user, income("500000")));

        assertTrue(e.getMessage().contains("500000"), e.getMessage());
        verifyNoInteractions(walletRepository);
    }

    @Test
    void residueAfterRulesWithoutDefaultWallet_isRejected() {
        // The 200000 rule fits; the 800000 left has no wallet. Throwing makes the caller's
        // transaction roll back, so the rule's allocation is not kept either.
        user.setDefaultWallet(null);
        when(ruleRepository.findByUserAndParentRuleIsNullAndIsActiveTrueOrderByUrutanAsc(user))
                .thenReturn(List.of(fixedRule("200000")));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> engine.executeAllocation(user, income("1000000")));

        assertTrue(e.getMessage().contains("800000"), e.getMessage());
    }

    @Test
    void residueWithInactiveDefaultWallet_isRejected() {
        defaultWallet.setIsActive(false);
        when(ruleRepository.findByUserAndParentRuleIsNullAndIsActiveTrueOrderByUrutanAsc(user))
                .thenReturn(List.of());

        assertThrows(IllegalArgumentException.class, () -> engine.executeAllocation(user, income("500000")));
        assertSaldo("0", defaultWallet);
    }

    @Test
    void rulesTakingEverything_needNoDefaultWallet() {
        user.setDefaultWallet(null);
        when(ruleRepository.findByUserAndParentRuleIsNullAndIsActiveTrueOrderByUrutanAsc(user))
                .thenReturn(List.of(percentRule("100")));

        engine.executeAllocation(user, income("1000000"));

        assertSaldo("1000000", targetWallet);
    }
}
