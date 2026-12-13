package com.smartcashflow.opp.service;

import com.smartcashflow.opp.model.Transaction;
import com.smartcashflow.opp.model.User;
import com.smartcashflow.opp.model.Wallet;
import com.smartcashflow.opp.repository.TransactionRepository;
import com.smartcashflow.opp.repository.UserRepository;
import com.smartcashflow.opp.repository.WalletRepository;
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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TransactionServiceTest {

    @Mock TransactionRepository transactionRepository;
    @Mock UserRepository userRepository;
    @Mock WalletRepository walletRepository;
    @Mock AllocationEngineService allocationEngineService;

    TransactionService service;
    UUID userId;

    @BeforeEach
    void setUp() {
        service = new TransactionService(transactionRepository, userRepository, walletRepository, allocationEngineService);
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

    private User userWithDefaultWallet(String saldo) {
        User fullUser = new User();
        fullUser.setUserId(userId);
        fullUser.setDefaultWallet(wallet(fullUser, saldo));
        when(userRepository.findById(userId)).thenReturn(Optional.of(fullUser));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> i.getArgument(0));
        return fullUser;
    }

    private Wallet wallet(User owner, String saldo) {
        Wallet w = new Wallet();
        w.setWalletId(UUID.randomUUID());
        w.setUser(owner);
        w.setSaldo(new BigDecimal(saldo));
        return w;
    }

    @Test
    void expense_doesNotTriggerAllocation() {
        userWithDefaultWallet("5000");

        Transaction saved = service.createTransaction(tx("1000", Transaction.TipeTransaksi.EXPENSE, userId));

        assertEquals(Transaction.TipeTransaksi.EXPENSE, saved.getTipe());
        verifyNoInteractions(allocationEngineService);
    }

    @Test
    void expense_withoutWallet_deductsFromDefaultWallet() {
        User fullUser = userWithDefaultWallet("5000");

        Transaction saved = service.createTransaction(tx("1000", Transaction.TipeTransaksi.EXPENSE, userId));

        assertEquals(0, new BigDecimal("4000").compareTo(fullUser.getDefaultWallet().getSaldo()));
        assertSame(fullUser.getDefaultWallet(), saved.getWallet());
        verify(walletRepository).save(fullUser.getDefaultWallet());
    }

    @Test
    void expense_withWallet_deductsFromThatWallet() {
        User fullUser = userWithDefaultWallet("5000");
        Wallet other = wallet(fullUser, "3000");
        when(walletRepository.findById(other.getWalletId())).thenReturn(Optional.of(other));
        Transaction t = tx("1000", Transaction.TipeTransaksi.EXPENSE, userId);
        Wallet ref = new Wallet();
        ref.setWalletId(other.getWalletId());
        t.setWallet(ref);

        service.createTransaction(t);

        assertEquals(0, new BigDecimal("2000").compareTo(other.getSaldo()));
        assertEquals(0, new BigDecimal("5000").compareTo(fullUser.getDefaultWallet().getSaldo()));
    }

    @Test
    void expense_insufficientBalance_isRejectedWithoutChanges() {
        User fullUser = userWithDefaultWallet("500");

        assertThrows(IllegalArgumentException.class,
                () -> service.createTransaction(tx("1000", Transaction.TipeTransaksi.EXPENSE, userId)));

        assertEquals(0, new BigDecimal("500").compareTo(fullUser.getDefaultWallet().getSaldo()));
        verify(transactionRepository, never()).save(any());
        verify(walletRepository, never()).save(any());
    }

    @Test
    void expense_withoutWalletOrDefault_isRejected() {
        User fullUser = new User();
        fullUser.setUserId(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(fullUser));

        assertThrows(IllegalArgumentException.class,
                () -> service.createTransaction(tx("1000", Transaction.TipeTransaksi.EXPENSE, userId)));
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void expense_fromAnotherUsersWallet_isRejected() {
        userWithDefaultWallet("5000");
        User stranger = new User();
        stranger.setUserId(UUID.randomUUID());
        Wallet foreign = wallet(stranger, "9000");
        when(walletRepository.findById(foreign.getWalletId())).thenReturn(Optional.of(foreign));
        Transaction t = tx("1000", Transaction.TipeTransaksi.EXPENSE, userId);
        t.setWallet(foreign);

        assertThrows(IllegalArgumentException.class, () -> service.createTransaction(t));
        assertEquals(0, new BigDecimal("9000").compareTo(foreign.getSaldo()));
    }

    @Test
    void expense_fromInactiveWallet_isRejected() {
        User fullUser = userWithDefaultWallet("5000");
        fullUser.getDefaultWallet().setIsActive(false);

        assertThrows(IllegalArgumentException.class,
                () -> service.createTransaction(tx("1000", Transaction.TipeTransaksi.EXPENSE, userId)));
        verify(walletRepository, never()).save(any());
    }
}
