// ============================================================
// src/features/payment/api.js
// Tập trung các hàm gọi HTTP liên quan đến thanh toán
// ============================================================
import apiClient from '@/shared/api/apiClient';

/**
 * Lấy thông tin đơn hàng để thanh toán
 */
export const getOrderDetail = (orderId) =>
  apiClient.get(`/orders/${orderId}`).then((r) => r.data);

export const initiateOrderPayment = (orderId, paymentMethod, returnUrl) =>
  apiClient
    .post(`/orders/${orderId}/initiate-payment`, { paymentMethod, returnUrl })
    .then((r) => r.data);

export const payOrderWithEscrow = (orderId, pinCode) =>
  apiClient
    .post(`/orders/${orderId}/pay-escrow`, { pinCode })
    .then((r) => r.data);

export const depositWallet = (amount, paymentMethod = 'VNPAY') =>
  apiClient
    .post('/wallets/deposit', { amount, paymentMethod })
    .then((r) => r.data);

export const verifyMomoReturn = (params) =>
  apiClient
    .get('/payments/momo/return', { params })
    .then((r) => r.data);

/**
 * Xác minh kết quả thanh toán VNPay
 */
export const verifyVnpayReturn = (queryString) =>
  apiClient
    .get(`/payments/vnpay/callback${queryString}`)
    .then((r) => r.data);
