package com.smartcashflow.opp.service;

import com.smartcashflow.opp.model.Transaction;
import com.smartcashflow.opp.model.User;
import com.smartcashflow.opp.repository.TransactionRepository;
import com.smartcashflow.opp.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TransactionServiceTest {

    @Mock TransactionRepository transactionRepository;
    @Mock UserRepository userRepository;
    @Mock AllocationEngineService allocationEngineService;

    TransactionService service;
    UUID userId;

    @BeforeEach
    void setUp() {
        service = new TransactionService(transactionRepository, userRepository, allocationEngineService);
        userId = UUID.randomUUID();
    }

    private Transaction tx(String nominal, Transaction.TipeTransaksi tipe, UUID uid) {
        Transaction t = new Transaction();
        if (uid != null) {
            User u = new User();
            u.setUserId(uid);
            t.setUser(u);
        }
        if (nominal != null) t.setNominal(new BigDecimal(nominal));
        t.setTipe(tipe);
        return t;
    }

    @Test
    void zeroNominal_isRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createTransaction(tx("0", Transaction.TipeTransaksi.INCOME, userId)));
        verifyNoInteractions(transactionRepository);
    }

    @Test
    void negativeNominal_isRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createTransaction(tx("-100", Transaction.TipeTransaksi.EXPENSE, userId)));
    }

    @Test
    void missingType_isRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createTransaction(tx("1000", null, userId)));
    }

    @Test
    void missingUser_isRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createTransaction(tx("1000", Transaction.TipeTransaksi.INCOME, null)));
    }

    @Test
    void unknownUser_isRejected() {
        when(userRepository.findById(userId)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> service.createTransaction(tx("1000", Transaction.TipeTransaksi.INCOME, userId)));
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void income_triggersAllocationWithReloadedUser() {
        User fullUser = new User();
        fullUser.setUserId(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(fullUser));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> i.getArgument(0));

        Transaction saved = service.createTransaction(tx("1000", Transaction.TipeTransaksi.INCOME, userId));

        verify(allocationEngineService).executeAllocation(fullUser, saved);
    }

    @Test
    void expense_doesNotTriggerAllocation() {
        User fullUser = new User();
        fullUser.setUserId(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(fullUser));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> i.getArgument(0));

        Transaction saved = service.createTransaction(tx("1000", Transaction.TipeTransaksi.EXPENSE, userId));

        assertEquals(Transaction.TipeTransaksi.EXPENSE, saved.getTipe());
        verifyNoInteractions(allocationEngineService);
    }
}
