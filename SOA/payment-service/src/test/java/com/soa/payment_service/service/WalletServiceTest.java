package com.soa.payment_service.service;

import com.soa.payment_service.dto.WalletDTO;
import com.soa.payment_service.dto.WalletTransactionDTO;
import com.soa.payment_service.entity.Wallet;
import com.soa.payment_service.entity.WalletTransaction;
import com.soa.payment_service.entity.WithdrawalRequest;
import com.soa.payment_service.repository.WalletRepository;
import com.soa.payment_service.repository.WalletTransactionRepository;
import com.soa.payment_service.repository.WithdrawalRequestRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    @Mock
    private WalletRepository walletRepository;
    @Mock
    private WalletTransactionRepository transactionRepository;
    @Mock
    private WithdrawalRequestRepository withdrawalRequestRepository;

    @InjectMocks
    private WalletService walletService;

    private Wallet sampleWallet(Long id, Long userId, String balance) {
        Wallet w = new Wallet();
        w.setId(id);
        w.setUserId(userId);
        w.setBalance(new BigDecimal(balance));
        w.setUpdatedAt(LocalDateTime.now());
        return w;
    }

    @Test
    void getMyWallet_found_returnsDTO() {
        Wallet w = sampleWallet(1L, 10L, "500000");
        when(walletRepository.findByUserId(10L)).thenReturn(Optional.of(w));

        WalletDTO dto = walletService.getMyWallet(10L);

        assertEquals(1L, dto.getId());
        assertEquals(new BigDecimal("500000"), dto.getBalance());
        assertEquals(10L, dto.getUserId());
    }

    @Test
    void getMyWallet_notFound_throwsRuntimeException() {
        when(walletRepository.findByUserId(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> walletService.getMyWallet(99L));
    }

    @Test
    void getMyHistory_returnsMappedTransactions() {
        Wallet w = sampleWallet(1L, 10L, "100000");
        WalletTransaction tx = new WalletTransaction();
        tx.setId(5L);
        tx.setAmount(new BigDecimal("60000"));
        tx.setDescription("Course sale");
        tx.setType(WalletTransaction.TransactionType.INCOME);
        tx.setCreatedAt(LocalDateTime.now());

        when(walletRepository.findByUserId(10L)).thenReturn(Optional.of(w));
        when(transactionRepository.findByWalletIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(tx));

        List<WalletTransactionDTO> history = walletService.getMyHistory(10L);

        assertEquals(1, history.size());
        assertEquals("INCOME", history.get(0).getType());
        assertEquals(new BigDecimal("60000"), history.get(0).getAmount());
    }

    @Test
    void requestWithdrawal_validAmount_deductsBalanceAndCreatesPendingRequest() {
        Wallet w = sampleWallet(1L, 10L, "200000");
        when(walletRepository.findByUserId(10L)).thenReturn(Optional.of(w));

        walletService.requestWithdrawal(10L, new BigDecimal("100000"), "VCB 123456");

        assertEquals(0, new BigDecimal("100000").compareTo(w.getBalance()));
        verify(walletRepository).save(w);

        ArgumentCaptor<WalletTransaction> txCaptor = ArgumentCaptor.forClass(WalletTransaction.class);
        verify(transactionRepository).save(txCaptor.capture());
        assertEquals(0, new BigDecimal("-100000").compareTo(txCaptor.getValue().getAmount()));
        assertEquals(WalletTransaction.TransactionType.WITHDRAWAL, txCaptor.getValue().getType());

        ArgumentCaptor<WithdrawalRequest> reqCaptor = ArgumentCaptor.forClass(WithdrawalRequest.class);
        verify(withdrawalRequestRepository).save(reqCaptor.capture());
        assertEquals(WithdrawalRequest.WithdrawalStatus.PENDING, reqCaptor.getValue().getStatus());
        assertEquals("VCB 123456", reqCaptor.getValue().getBankInfo());
    }

    @Test
    void requestWithdrawal_insufficientBalance_throwsRuntimeException() {
        Wallet w = sampleWallet(1L, 10L, "30000");
        when(walletRepository.findByUserId(10L)).thenReturn(Optional.of(w));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> walletService.requestWithdrawal(10L, new BigDecimal("50000"), "VCB"));
        assertTrue(ex.getMessage().contains("không đủ"));
        verify(walletRepository, never()).save(any());
    }

    @Test
    void requestWithdrawal_belowMinimum50k_throwsRuntimeException() {
        Wallet w = sampleWallet(1L, 10L, "200000");
        when(walletRepository.findByUserId(10L)).thenReturn(Optional.of(w));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> walletService.requestWithdrawal(10L, new BigDecimal("49999"), "VCB"));
        assertTrue(ex.getMessage().contains("50.000"));
        verify(walletRepository, never()).save(any());
    }

    @Test
    void processRevenueShare_noExistingWallet_createsWalletAndCredits60Percent() {
        when(walletRepository.findByUserId(7L)).thenReturn(Optional.empty());
        when(walletRepository.save(any(Wallet.class))).thenAnswer(inv -> inv.getArgument(0));

        walletService.processRevenueShare(7L, new BigDecimal("100000"), "Java Pro");

        ArgumentCaptor<Wallet> walletCaptor = ArgumentCaptor.forClass(Wallet.class);
        verify(walletRepository, times(2)).save(walletCaptor.capture());
        Wallet finalWallet = walletCaptor.getAllValues().get(1);
        assertEquals(0, new BigDecimal("60000").compareTo(finalWallet.getBalance()));

        ArgumentCaptor<WalletTransaction> txCaptor = ArgumentCaptor.forClass(WalletTransaction.class);
        verify(transactionRepository).save(txCaptor.capture());
        assertEquals(0, new BigDecimal("60000").compareTo(txCaptor.getValue().getAmount()));
        assertEquals(WalletTransaction.TransactionType.INCOME, txCaptor.getValue().getType());
    }

    @Test
    void approveWithdrawal_updatesStatusToApproved() {
        WithdrawalRequest req = new WithdrawalRequest();
        req.setId(3L);
        req.setStatus(WithdrawalRequest.WithdrawalStatus.PENDING);
        when(withdrawalRequestRepository.findById(3L)).thenReturn(Optional.of(req));

        walletService.approveWithdrawal(3L);

        assertEquals(WithdrawalRequest.WithdrawalStatus.APPROVED, req.getStatus());
        verify(withdrawalRequestRepository).save(req);
    }
}
