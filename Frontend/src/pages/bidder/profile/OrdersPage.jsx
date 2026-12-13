import { useState, useEffect } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Package, Truck, Star } from 'lucide-react';
import apiClient from '@/shared/api/apiClient';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';

export default function OrdersPage() {
    const navigate = useNavigate();
    const [searchParams, setSearchParams] = useSearchParams();
    
    // Default sub-tab from URL query ?sub=purchases or default to purchases
    const initialTab = searchParams.get('sub') || 'purchases';
    const [activeTab, setActiveTab] = useState(initialTab);

    const [purchases, setPurchases] = useState([]);
    const [sales, setSales] = useState([]);
    const [showShippingModal, setShowShippingModal] = useState(null);
    const [shippingInfo, setShippingInfo] = useState({ carrier_name: '', tracking_number: '', estimated_delivery: '' });
    const [showReviewModal, setShowReviewModal] = useState(null); 
    const [reviewInfo, setReviewInfo] = useState({ rating: 5, comment: '' });

    useEffect(() => {
        // Sync state to URL when tab changes manually
        if (activeTab !== searchParams.get('sub')) {
            setSearchParams({ sub: activeTab });
        }
    }, [activeTab, setSearchParams, searchParams]);

    useEffect(() => {
        // Fetch data
        apiClient.get('/orders/me/purchases')
            .then(res => setPurchases(Array.isArray(res.data) ? res.data : []))
            .catch(console.error);

        apiClient.get('/orders/me/sales')
            .then(res => setSales(Array.isArray(res.data) ? res.data : []))
            .catch(console.error);
    }, []);

    const handleUpdateShipping = async () => {
        if(!shippingInfo.carrier_name || !shippingInfo.tracking_number || !shippingInfo.estimated_delivery) {
            alert("Vui lòng điền đầy đủ thông tin vận chuyển và ngày dự kiến");
            return;
        }
        try {
            await apiClient.post(`/orders/${showShippingModal}/shipping`, {
                shippingProvider: shippingInfo.carrier_name,
                trackingCode: shippingInfo.tracking_number,
            });
            alert("Cập nhật vận đơn thành công!");
            setShowShippingModal(null);
            apiClient.get('/orders/me/sales').then(res => setSales(Array.isArray(res.data) ? res.data : []));
        } catch (error) {
            alert(error.response?.data?.detail || error.response?.data?.message || "Lỗi cập nhật vận đơn");
        }
    };

    const handleConfirmReceipt = async (orderId) => {
        if(!window.confirm("Bạn xác nhận đã nhận được hàng và hài lòng với sản phẩm?")) return;
        try {
            await apiClient.post(`/orders/${orderId}/confirm-delivery`);
            alert("Xác nhận đã nhận hàng thành công!");
            apiClient.get('/orders/me/purchases').then(res => setPurchases(Array.isArray(res.data) ? res.data : []));
        } catch (error) {
            alert(error.response?.data?.detail || error.response?.data?.message || "Lỗi xác nhận");
        }
    };

    const handleReview = async () => {
        try {
            await apiClient.post(`/orders/${showReviewModal}/complete`, reviewInfo);
            alert("Đã gửi đánh giá thành công!");
            setShowReviewModal(null);
            apiClient.get('/orders/me/purchases').then(res => setPurchases(Array.isArray(res.data) ? res.data : []));
        } catch (error) {
            alert(error.response?.data?.detail || error.response?.data?.message || "Lỗi gửi đánh giá");
        }
    };

    const StatusBadge = ({ status }) => {
        const map = {
            'PENDING_PAYMENT': { label: 'Chờ thanh toán', cls: 'bg-amber-50 text-amber-700 border-amber-200' },
            'PAID':            { label: 'Đã thanh toán',  cls: 'bg-sky-50 text-sky-700 border-sky-200' },
            'SHIPPING':        { label: 'Đang giao hàng', cls: 'bg-indigo-50 text-indigo-700 border-indigo-200' },
            'COMPLETED':       { label: 'Hoàn thành',    cls: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
            'CANCELLED':       { label: 'Đã hủy',        cls: 'bg-red-50 text-red-700 border-red-200' },
            'DISPUTED':        { label: 'Tranh chấp',    cls: 'bg-orange-50 text-orange-700 border-orange-200' },
        };
        const { label, cls } = map[status] || { label: status, cls: 'bg-black/5 text-[#746b62] border-black/10' };
        return <span className={`text-[10px] uppercase tracking-[0.1em] font-bold px-3 py-1.5 border rounded-full whitespace-nowrap ${cls}`}>{label}</span>;
    };

    return (
        <div className="space-y-6 animate-fade-in">
            {/* Shipping Modal */}
            {showShippingModal && (
                <div className="fixed inset-0 bg-black/80 backdrop-blur-md z-[100] flex items-center justify-center p-4">
                    <div className="bg-[#FFF8ED] max-w-md w-full p-8 border border-[#9A6A2F]/25 shadow-[0_40px_120px_rgba(47,36,24,0.18)] animate-fade-in">
                        <h3 className="font-serif text-2xl text-[#2F2418] mb-6 flex items-center gap-2"><Truck className="w-5 h-5 text-[#9A6A2F]" /> Cập nhật vận đơn</h3>
                        <div className="space-y-4">
                            <div>
                                <label className="text-sm font-semibold text-[#9A6A2F] mb-1.5 block">Đơn vị vận chuyển</label>
                                <input type="text" placeholder="GHTK, Viettel Post, DHL..." value={shippingInfo.carrier_name}
                                    onChange={(e) => setShippingInfo({...shippingInfo, carrier_name: e.target.value})}
                                    className="w-full bg-[#F8F1E6] border border-[#9A6A2F]/25 px-4 py-2.5 text-sm text-[#2F2418] placeholder:text-[#2F2418]/30 focus:outline-none focus:ring-2 focus:ring-[#9A6A2F]/20 focus:border-[#9A6A2F]/60" />
                            </div>
                            <div>
                                <label className="text-sm font-semibold text-[#9A6A2F] mb-1.5 block">Mã vận đơn</label>
                                <input type="text" placeholder="Tracking number" value={shippingInfo.tracking_number}
                                    onChange={(e) => setShippingInfo({...shippingInfo, tracking_number: e.target.value})}
                                    className="w-full bg-[#F8F1E6] border border-[#9A6A2F]/25 px-4 py-2.5 text-sm text-[#2F2418] placeholder:text-[#2F2418]/30 focus:outline-none focus:ring-2 focus:ring-[#9A6A2F]/20 focus:border-[#9A6A2F]/60" />
                            </div>
                            <div>
                                <label className="text-sm font-semibold text-[#9A6A2F] mb-1.5 block">Ngày dự kiến giao</label>
                                <input type="date" value={shippingInfo.estimated_delivery}
                                    onChange={(e) => setShippingInfo({...shippingInfo, estimated_delivery: e.target.value})}
                                    className="w-full bg-[#F8F1E6] border border-[#9A6A2F]/25 px-4 py-2.5 text-sm text-[#2F2418] focus:outline-none focus:ring-2 focus:ring-[#9A6A2F]/20 focus:border-[#9A6A2F]/60" />
                            </div>
                            <div className="flex gap-3 pt-2">
                                <button onClick={() => setShowShippingModal(null)} className="flex-1 py-2.5 border border-[#9A6A2F]/25 text-sm font-semibold text-[#2F2418]/70 hover:bg-white/[0.04] hover:text-[#2F2418]">Hủy</button>
                                <button onClick={handleUpdateShipping} className="flex-1 bg-[#9A6A2F] text-[#F8F1E6] font-bold py-2.5 justify-center inline-flex items-center">Xác nhận</button>
                            </div>
                        </div>
                    </div>
                </div>
            )}

            {/* Review Modal */}
            {showReviewModal && (
                <div className="fixed inset-0 bg-black/80 backdrop-blur-md z-[100] flex items-center justify-center p-4">
                    <div className="bg-[#FFF8ED] max-w-md w-full p-8 border border-[#9A6A2F]/25 shadow-[0_40px_120px_rgba(47,36,24,0.18)] animate-fade-in">
                        <h3 className="font-serif text-2xl text-[#2F2418] mb-2 flex items-center gap-2"><Star className="w-5 h-5 text-[#9A6A2F]" /> Đánh giá sản phẩm</h3>
                        <p className="text-xs text-[#2F2418]/45 mb-6">Trải nghiệm của bạn giúp cộng đồng tin cậy hơn</p>
                        <div className="space-y-5">
                            <div>
                                <label className="text-sm font-semibold text-[#9A6A2F] mb-3 block text-center">Mức độ hài lòng ({reviewInfo.rating}/5)</label>
                                <div className="flex justify-center gap-2">
                                    {[1, 2, 3, 4, 5].map(star => (
                                        <button key={star} onClick={() => setReviewInfo({...reviewInfo, rating: star})}
                                            className="text-3xl hover:scale-110 transition-transform text-amber-400">
                                            {star <= reviewInfo.rating ? '★' : '☆'}
                                        </button>
                                    ))}
                                </div>
                            </div>
                            <div>
                                <label className="text-sm font-semibold text-[#9A6A2F] mb-1.5 block">Nhận xét</label>
                                <textarea rows="3" placeholder="Sản phẩm có đúng mô tả không?..." value={reviewInfo.comment}
                                    onChange={(e) => setReviewInfo({...reviewInfo, comment: e.target.value})}
                                    className="w-full bg-[#F8F1E6] border border-[#9A6A2F]/25 px-4 py-2.5 text-sm text-[#2F2418] placeholder:text-[#2F2418]/30 focus:outline-none focus:ring-2 focus:ring-[#9A6A2F]/20 focus:border-[#9A6A2F]/60 resize-none" />
                            </div>
                            <div className="flex gap-3">
                                <button onClick={() => setShowReviewModal(null)} className="flex-1 py-2.5 border border-[#9A6A2F]/25 text-sm font-semibold text-[#2F2418]/70 hover:bg-white/[0.04] hover:text-[#2F2418]">Hủy</button>
                                <button onClick={handleReview} className="flex-1 bg-[#9A6A2F] text-[#F8F1E6] font-bold py-2.5 justify-center inline-flex items-center">Gửi đánh giá</button>
                            </div>
                        </div>
                    </div>
                </div>
            )}

            <Card className="bg-[#fffdf8] p-8">
                <div className="flex flex-col md:flex-row md:items-center justify-between mb-8 gap-4 border-b border-[#1c1815]/10 pb-4">
                    <h3 className="font-serif text-2xl text-[#1c1815] flex items-center gap-3">
                        <Package className="w-6 h-6 text-[#9A6A2F]" /> Đơn Hàng Của Tôi
                    </h3>
                    <div className="flex bg-[#f2ece2] p-1.5 rounded-lg border border-[#1c1815]/5 w-full md:w-auto">
                        <button onClick={() => setActiveTab('purchases')} className={`flex-1 md:w-32 py-2 text-xs font-bold transition-all rounded-md ${activeTab === 'purchases' ? 'bg-[#fffdf8] text-[#1c1815] shadow-sm' : 'text-[#746b62] hover:text-[#1c1815]'}`}>Đơn Mua</button>
                        <button onClick={() => setActiveTab('sales')} className={`flex-1 md:w-32 py-2 text-xs font-bold transition-all rounded-md ${activeTab === 'sales' ? 'bg-[#fffdf8] text-[#1c1815] shadow-sm' : 'text-[#746b62] hover:text-[#1c1815]'}`}>Đơn Bán</button>
                    </div>
                </div>

                {activeTab === 'purchases' && (
                    <div className="space-y-4 mt-6">
                        {purchases.length === 0 ? (
                            <div className="py-16 text-center text-sm text-[#746b62] bg-[#f2ece2]/30 rounded-xl">Chưa có đơn mua nào</div>
                        ) : (
                            purchases.map(p => (
                                <Card key={p.id} className="flex flex-col md:flex-row gap-4 p-5 items-start md:items-center justify-between border border-[#1c1815]/5 hover:border-[#1c1815]/20 hover:shadow-md transition-all bg-[#fffdf8]">
                                    <div className="flex gap-4 items-center w-full md:w-auto">
                                        {p.productImageUrl ? (
                                            <img src={p.productImageUrl} alt={p.productName} className="w-20 h-20 object-cover rounded-lg border border-[#1c1815]/5" />
                                        ) : (
                                            <div className="w-20 h-20 bg-[#f2ece2] rounded-lg flex items-center justify-center">
                                                <Package className="w-8 h-8 text-[#746b62]/50" />
                                            </div>
                                        )}
                                        <div className="flex-1">
                                            <p className="text-lg font-serif text-[#1c1815] line-clamp-1">{p.productName || 'N/A'}</p>
                                            {p.sellerName && <p className="text-xs text-[#746b62] mt-1">Bán bởi: <span className="font-semibold text-[#1c1815]">{p.sellerName}</span></p>}
                                            <p className="text-xs text-[#746b62] mt-1">{p.createdAt ? new Date(p.createdAt).toLocaleDateString('vi-VN') : '-'}</p>
                                        </div>
                                    </div>
                                    
                                    <div className="flex flex-col md:flex-row items-start md:items-center gap-6 w-full md:w-auto mt-4 md:mt-0 pt-4 md:pt-0 border-t md:border-t-0 border-[#1c1815]/5">
                                        <div className="text-left md:text-right">
                                            <p className="text-[10px] text-[#746b62] font-bold uppercase tracking-wider mb-1">Tổng tiền</p>
                                            <p className="text-lg font-serif font-bold text-[#1c1815]">{(p.totalAmount || 0).toLocaleString('vi-VN')} <span className="text-sm">đ</span></p>
                                        </div>
                                        
                                        <div className="flex flex-col gap-3 min-w-[140px] items-start md:items-end">
                                            <StatusBadge status={p.status} />
                                            <div className="flex flex-wrap gap-2 w-full justify-start md:justify-end">
                                                {p.status === 'PENDING_PAYMENT' && (
                                                    <Button onClick={() => navigate(`/orders/${p.id}/pay`)} variant="primary" className="py-1.5 px-3 text-xs w-full">Thanh toán</Button>
                                                )}
                                                {p.status === 'SHIPPING' && (
                                                    <Button onClick={() => setShowReviewModal(p.id)} variant="outline" className="py-1.5 px-3 text-xs w-full">Đã nhận hàng</Button>
                                                )}
                                                {(p.status === 'PAID' || p.status === 'SHIPPING') && (
                                                    <Button onClick={() => navigate(`/orders/${p.id}/dispute`)} variant="outline" className="py-1.5 px-3 text-xs w-full text-orange-600 border-orange-200 hover:bg-orange-50">Khiếu nại</Button>
                                                )}
                                                {p.status === 'COMPLETED' && !p.ratingScore && (
                                                    <Button onClick={() => setShowReviewModal(p.id)} variant="outline" className="py-1.5 px-3 text-xs w-full">Đánh giá</Button>
                                                )}
                                                {p.ratingScore && (
                                                    <span className="py-1.5 px-3 text-xs font-bold text-amber-500 w-full text-center md:text-right">Đã đánh giá ⭐{p.ratingScore}</span>
                                                )}
                                                {p.auctionId && (
                                                    <button onClick={() => navigate(`/auctions/${p.auctionId}`)} className="text-[10px] uppercase tracking-wider font-bold text-[#746b62] hover:text-[#1c1815] underline underline-offset-4 mt-2 w-full text-left md:text-right transition-colors">Xem phiên đấu giá</button>
                                                )}
                                            </div>
                                        </div>
                                    </div>
                                </Card>
                            ))
                        )}
                    </div>
                )}

                {activeTab === 'sales' && (
                    <div className="space-y-4 mt-6">
                        {sales.length === 0 ? (
                            <div className="py-16 text-center text-sm text-[#746b62] bg-[#f2ece2]/30 rounded-xl">Chưa có đơn bán nào</div>
                        ) : (
                            sales.map(s => (
                                <Card key={s.id} className="flex flex-col md:flex-row gap-4 p-5 items-start md:items-center justify-between border border-[#1c1815]/5 hover:border-[#1c1815]/20 hover:shadow-md transition-all bg-[#fffdf8]">
                                    <div className="flex gap-4 items-center w-full md:w-auto">
                                        {s.productImageUrl ? (
                                            <img src={s.productImageUrl} alt={s.productName} className="w-20 h-20 object-cover rounded-lg border border-[#1c1815]/5" />
                                        ) : (
                                            <div className="w-20 h-20 bg-[#f2ece2] rounded-lg flex items-center justify-center">
                                                <Package className="w-8 h-8 text-[#746b62]/50" />
                                            </div>
                                        )}
                                        <div className="flex-1">
                                            <p className="text-lg font-serif text-[#1c1815] line-clamp-1">{s.productName || 'N/A'}</p>
                                            {s.buyerName && <p className="text-xs text-[#746b62] mt-1">Mua bởi: <span className="font-semibold text-[#1c1815]">{s.buyerName}</span></p>}
                                            <p className="text-xs text-[#746b62] mt-1">{s.createdAt ? new Date(s.createdAt).toLocaleDateString('vi-VN') : '-'}</p>
                                        </div>
                                    </div>
                                    
                                    <div className="flex flex-col md:flex-row items-start md:items-center gap-6 w-full md:w-auto mt-4 md:mt-0 pt-4 md:pt-0 border-t md:border-t-0 border-[#1c1815]/5">
                                        <div className="text-left md:text-right">
                                            <p className="text-[10px] text-[#746b62] font-bold uppercase tracking-wider mb-1">Tổng tiền</p>
                                            <p className="text-lg font-serif font-bold text-[#1c1815]">{(s.totalAmount || 0).toLocaleString('vi-VN')} <span className="text-sm">đ</span></p>
                                        </div>
                                        
                                        <div className="flex flex-col gap-3 min-w-[140px] items-start md:items-end">
                                            <StatusBadge status={s.status} />
                                            <div className="flex flex-wrap gap-2 w-full justify-start md:justify-end">
                                                {s.status === 'PAID' && (
                                                    <Button onClick={() => setShowShippingModal(s.id)} variant="primary" className="py-1.5 px-3 text-xs w-full gap-2">
                                                        <Truck className="w-3.5 h-3.5" /> Gửi hàng
                                                    </Button>
                                                )}
                                                {s.auctionId && (
                                                    <button onClick={() => navigate(`/auctions/${s.auctionId}`)} className="text-[10px] uppercase tracking-wider font-bold text-[#746b62] hover:text-[#1c1815] underline underline-offset-4 mt-2 w-full text-left md:text-right transition-colors">Xem phiên đấu giá</button>
                                                )}
                                            </div>
                                        </div>
                                    </div>
                                </Card>
                            ))
                        )}
                    </div>
                )}
            </Card>
        </div>
    );
}
