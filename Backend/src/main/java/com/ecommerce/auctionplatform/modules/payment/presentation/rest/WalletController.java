package com.ecommerce.auctionplatform.modules.payment.presentation.rest;

import com.ecommerce.auctionplatform.modules.payment.application.dto.command.PaymentCommand;
import com.ecommerce.auctionplatform.modules.payment.application.dto.command.RequestWithdrawalCommand;
import com.ecommerce.auctionplatform.modules.payment.application.dto.command.SetupPinCommand;
import com.ecommerce.auctionplatform.modules.payment.application.port.in.PaymentUseCase;
import com.ecommerce.auctionplatform.modules.payment.application.port.in.WalletUseCase;
import com.ecommerce.auctionplatform.modules.payment.domain.enums.PaymentMethod;
import com.ecommerce.auctionplatform.modules.payment.presentation.dto.request.PinSetupRequest;
import com.ecommerce.auctionplatform.modules.payment.presentation.dto.request.WithdrawRequest;
import com.ecommerce.auctionplatform.modules.payment.presentation.dto.response.DepositResponse;
import com.ecommerce.auctionplatform.modules.payment.presentation.dto.response.PaymentResponse;
import com.ecommerce.auctionplatform.modules.payment.presentation.dto.response.TransactionResponse;
import com.ecommerce.auctionplatform.modules.payment.presentation.mapper.PaymentResponseMapper;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/wallets")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class WalletController {
    WalletUseCase walletService;
    PaymentUseCase paymentUseCase;
    PaymentResponseMapper responseMapper;

    @PostMapping("/pin/setup")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setupPin(@Valid @RequestBody PinSetupRequest request) {
        walletService.setupPin(SetupPinCommand.builder()
                .firebaseIdToken(request.firebaseIdToken())
                .newPin(request.newPin())
                .build());
    }

    @PostMapping("/deposit/request")
    public DepositResponse requestDeposit(@RequestParam Long amount, @RequestParam String provider) {
        PaymentMethod method;
        try {
            method = PaymentMethod.valueOf(provider.toUpperCase());
        } catch (IllegalArgumentException ex) {
            return new DepositResponse(null, "Payment method not avalible");
        }

        PaymentCommand command = PaymentCommand.builder()
                .amount(amount.doubleValue())
                .orderInfo("Nạp tiền vào ví")
                .method(method)
                .referenceId(UUID.randomUUID().toString())
                .build();
        PaymentResponse payRes = responseMapper.toPaymentResponse(paymentUseCase.createPayment(command));

        return new DepositResponse(payRes.paymentUrl(), null);
    }

    @PostMapping("/withdraw")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void requestWithdraw(@Valid @RequestBody WithdrawRequest request) {
        walletService.requestWithdrawal(new RequestWithdrawalCommand(
                request.getBank(),
                request.getAccount_number(),
                BigDecimal.valueOf(request.getAmount())));
    }

    @GetMapping("/history")
    public List<TransactionResponse> getWalletHistory() {
        return responseMapper.toTransactionResponses(walletService.getMyWalletHistory());
    }
}
