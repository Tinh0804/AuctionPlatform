import { useEffect, useMemo, useRef, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowUpRight, ChevronLeft, Clock3, Gavel, Info, Minus, Plus, Radio, TrendingUp, Award, Users } from 'lucide-react';
import apiClient from '@/shared/api/apiClient';
import { getApiErrorMessage } from '@/shared/api/apiHelpers';
import Skeleton from '@/shared/ui/Skeleton';
import Confetti from '@/shared/ui/Confetti';
import { useToast } from '@/shared/ui/Toast';
import { useStomp } from '@/shared/hooks/useStomp';
import { TOKEN_KEY } from '@/config/constants';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';

const money = value => Number(value || 0).toLocaleString('vi-VN');
const statusLabel = { ACTIVE: 'Đang diễn ra', PENDING: 'Sắp bắt đầu', CLOSED: 'Đã chốt phiên', ENDED: 'Đã kết thúc', FAILED: 'Thất bại', CANCELLED: 'Đã hủy' };
const statusColors = {
    ACTIVE: 'bg-emerald-900/10 text-emerald-900 border-emerald-900/20',
    PENDING: 'bg-[#9A6A2F]/10 text-[#9A6A2F] border-[#9A6A2F]/20',
    CLOSED: 'bg-[#1c1815]/10 text-[#1c1815] border-[#1c1815]/20',
    ENDED: 'bg-[#1c1815]/10 text-[#1c1815] border-[#1c1815]/20',
    FAILED: 'bg-red-800/10 text-red-800 border-red-800/20',
    CANCELLED: 'bg-[#746b62]/10 text-[#746b62] border-[#746b62]/20',
};

function getCurrentUserId() {
    const token = localStorage.getItem(TOKEN_KEY);
    if (!token) return null;
    try {
        return JSON.parse(atob(token.split('.')[1]))?.user_id || null;
    } catch {
        return null;
    }
}

function getParts(label) {
    const match = label?.match(/(\d+)d\s+(\d+)h\s+(\d+)m\s+(\d+)s/);
    return match ? [match[1], match[2], match[3], match[4]] : null;
}

export default function AuctionDetail() {
    const { id } = useParams();
    const [auction, setAuction] = useState(null);
    const [bids, setBids] = useState([]);
    const [bidAmount, setBidAmount] = useState(0);
    const [errorMsg, setErrorMsg] = useState('');
    const [activeImage, setActiveImage] = useState('');
    const [timeLeft, setTimeLeft] = useState('');
    const [viewerCount, setViewerCount] = useState(0);
    const [showConfetti, setShowConfetti] = useState(false);
    const { toast } = useToast();
    const closeSyncTriggered = useRef(false);
    const latestOwnBid = useRef(null);
    const currentUserId = useMemo(getCurrentUserId, []);

    const loadData = () => {
        apiClient.get(`/auctions/${id}`).then(res => {
            const data = res.data;
            if (data) {
                const cover = data.images?.find(img => img.is_cover || img.isCover)?.url || data.images?.[0]?.url || '';
                setAuction(data);
                if (!activeImage) setActiveImage(cover);
                const current = data.currentPrice != null ? data.currentPrice : (data.current_price || 0);
                const step = data.stepPrice != null ? data.stepPrice : (data.step_price || 0);
                setBidAmount(current + step);
            }
        }).catch(console.error);
        apiClient.get(`/auctions/${id}/bids`)
            .then(res => setBids(Array.isArray(res.data) ? res.data : []))
            .catch(console.error);
    };

    useEffect(() => {
        closeSyncTriggered.current = false;
        setViewerCount(0);
        loadData();
    // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [id]);

    useStomp({
        deps: [id],
        onConnect: (stompClient) => {
            stompClient.subscribe(`/topic/auction/${id}`, function (messageOutput) {
                const data = JSON.parse(messageOutput.body);
                if (data.type === 'new_bid') {
                    const bidValue = Number(data.bid_amount || 0);
                    if (data.end_time) {
                        setAuction(prev => prev ? { ...prev, end_time: data.end_time } : prev);
                        closeSyncTriggered.current = false;
                    }
                    const isOwnBidEcho = data.bidder_id
                        ? String(data.bidder_id) === String(currentUserId)
                        : latestOwnBid.current === bidValue;
                    if (isOwnBidEcho) {
                        latestOwnBid.current = null;
                    } else if (bidValue > 0) {
                        toast.warning(`Bạn vừa bị vượt giá: ${money(bidValue)} đ.`, 6500);
                    }
                    if (data.extended) {
                        toast.info('Có lượt đặt giá trong 10 giây cuối, phiên đã được gia hạn thêm 1 phút.', 6500);
                    }
                    loadData();
                }
                if (data.type === 'auction_ended') loadData();
            });

            stompClient.subscribe(`/topic/auction/${id}/status`, function (messageOutput) {
                const data = JSON.parse(messageOutput.body);
                if (data.type === 'viewer_count') {
                    setViewerCount(Number(data.viewer_count || 0));
                }
            });
        }
    });

    useEffect(() => {
        if (!auction || !['ACTIVE', 'PENDING', 'APPROVED'].includes(auction.status)) {
            setTimeLeft('Đã kết thúc');
            return undefined;
        }
        const tick = () => {
            const isWaiting = auction.status === 'PENDING' || auction.status === 'APPROVED';
            const targetTimeStr = isWaiting ? (auction.startTime || auction.start_time) : (auction.endTime || auction.end_time);
            const targetTime = new Date(targetTimeStr).getTime();
            const distance = targetTime - Date.now();
            
            if (distance < 0) {
                setTimeLeft(isWaiting ? 'Đang mở phiên...' : 'Đang chờ chốt phiên...');
                if (!closeSyncTriggered.current) {
                    closeSyncTriggered.current = true;
                    setTimeout(loadData, 1000);
                }
                return;
            }
            const d = Math.floor(distance / 86400000);
            const h = Math.floor((distance % 86400000) / 3600000);
            const m = Math.floor((distance % 3600000) / 60000);
            const s = Math.floor((distance % 60000) / 1000);
            setTimeLeft(`${d}d ${h}h ${m}m ${s}s`);
        };
        tick();
        const timer = setInterval(tick, 1000);
        return () => clearInterval(timer);
    }, [auction]);

    const handlePlaceBid = async () => {
        setErrorMsg('');
        try {
            await apiClient.post(`/auctions/${id}/bid`, { bidAmount: bidAmount });
            latestOwnBid.current = Number(bidAmount);
            toast.success(`Đặt giá thành công: ${money(bidAmount)} đ.`, 4500);
            setShowConfetti(true);
            setTimeout(() => setShowConfetti(false), 4500);
        } catch (error) {
            const message = getApiErrorMessage(error, 'Lỗi tham gia đấu giá');
            setErrorMsg(message);
            toast.error(message, 5500);
        }
    };

    const stats = useMemo(() => {
        if (!auction) return null;
        const bidderCount = new Set(bids.map(bid => bid.bidderName || bid.bidder_name).filter(Boolean)).size;
        const startPrice = auction.startPrice != null ? auction.startPrice : auction.start_price;
        const currentPrice = auction.currentPrice != null ? auction.currentPrice : auction.current_price;
        const uplift = startPrice ? Math.max(0, Math.round(((currentPrice - startPrice) / startPrice) * 100)) : 0;
        return { bidders: bidderCount, bidCount: bids.length, uplift, viewers: viewerCount };
    }, [auction, bids, viewerCount]);

    if (!auction) return (
        <div className="mx-auto max-w-7xl px-4 py-16">
            <Skeleton.Detail />
        </div>
    );

    const isActive = auction.status === 'ACTIVE';
    const isOwner = currentUserId && (auction.sellerId === currentUserId || auction.seller_id === currentUserId);
    const topBid = bids[0];
    const isLeading = currentUserId && topBid && (topBid.bidderId === currentUserId || topBid.bidder_id === currentUserId);
    const parts = getParts(timeLeft);
    const currentPrice = auction.currentPrice != null ? auction.currentPrice : auction.current_price;
    const stepPrice = auction.stepPrice != null ? auction.stepPrice : auction.step_price;
    const minBid = currentPrice + stepPrice;
    const thumbs = auction.images || [];

    return (
        <div className="min-h-screen bg-[#fbfaf7] text-[#1c1815] pb-24">
            {showConfetti && <Confetti />}
            
            {/* Header Section */}
            <div className="bg-[#ece4d8] border-b border-[#1c1815]/10 pt-8 pb-12 relative overflow-hidden">
                <div className="absolute inset-0 opacity-40 [background-image:linear-gradient(rgba(154,106,47,0.06)_1px,transparent_1px),linear-gradient(90deg,rgba(154,106,47,0.05)_1px,transparent_1px)] [background-size:72px_72px]" />
                <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 relative z-10">
                    <Link to="/auctions" className="inline-flex items-center gap-2 text-xs font-bold uppercase tracking-widest text-[#9A6A2F] hover:text-[#1c1815] transition-colors mb-6">
                        <ChevronLeft className="h-4 w-4" /> Danh sách phiên
                    </Link>
                    
                    <div className="flex items-center gap-3 mb-4">
                        <span className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-bold uppercase tracking-wider border bg-white/50 backdrop-blur-sm ${statusColors[auction.status] || statusColors.CLOSED}`}>
                            {isActive && <span className="w-1.5 h-1.5 rounded-full bg-current animate-pulse" />}
                            {statusLabel[auction.status] || auction.status}
                        </span>
                        {isActive && (
                            <span className="inline-flex items-center gap-1.5 text-xs font-bold text-red-600 bg-red-50/80 backdrop-blur-sm px-3 py-1 rounded-full border border-red-100">
                                <Radio className="h-3.5 w-3.5 animate-pulse" /> LIVE
                            </span>
                        )}
                    </div>
                    
                    <h1 className="font-serif text-3xl sm:text-4xl lg:text-5xl font-medium text-[#1c1815] leading-tight max-w-4xl">
                        {auction.productName || auction.product_name}
                    </h1>
                    {auction.categoryName && (
                        <p className="mt-4 text-sm font-semibold text-[#746b62]">
                            Lô • <span className="text-[#1c1815]">{auction.categoryName}</span>
                        </p>
                    )}
                </div>
            </div>

            <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 -mt-6 relative z-20">
                <div className="flex flex-col lg:grid lg:grid-cols-12 gap-6 lg:gap-8">
                    
                    {/* Left Column - Image & Description (Span 7) */}
                    <div className="lg:col-span-7 flex flex-col gap-6">
                        {/* Image Gallery */}
                        <Card className="overflow-hidden bg-[#fffdf8] p-2 border-[#1c1815]/10 shadow-[0_8px_30px_rgba(28,24,21,0.04)]">
                            <div className="aspect-[4/3] w-full rounded-lg overflow-hidden bg-[#f2ece2] mb-2 relative group">
                                {activeImage ? (
                                    <img src={activeImage} alt="Cover" className="w-full h-full object-contain transition-transform duration-700 group-hover:scale-105" />
                                ) : (
                                    <div className="w-full h-full flex items-center justify-center">
                                        <Gavel className="h-16 w-16 text-[#9A6A2F]/20" />
                                    </div>
                                )}
                            </div>
                            {thumbs.length > 1 && (
                                <div className="flex gap-2 overflow-x-auto p-1 scrollbar-hide">
                                    {thumbs.map((img, idx) => (
                                        <button 
                                            key={idx} 
                                            onClick={() => setActiveImage(img.url)}
                                            className={`relative flex-shrink-0 w-20 h-20 rounded-md overflow-hidden border-2 transition-all ${activeImage === img.url ? 'border-[#1c1815]' : 'border-transparent hover:border-[#1c1815]/30 opacity-70 hover:opacity-100'}`}
                                        >
                                            <img src={img.url} alt="" className="w-full h-full object-cover" />
                                        </button>
                                    ))}
                                </div>
                            )}
                        </Card>

                        {/* Quick Stats Grid */}
                        <div className="grid grid-cols-3 gap-4 sm:gap-6">
                            <div className="flex flex-col items-center justify-center py-4 border-t border-[#1c1815]/10">
                                <Users className="h-5 w-5 text-[#9A6A2F] mb-2" />
                                <span className="font-serif text-2xl text-[#1c1815]">{stats.viewers}</span>
                                <span className="text-[10px] font-bold uppercase tracking-widest text-[#746b62] mt-1">Đang xem</span>
                            </div>
                            <div className="flex flex-col items-center justify-center py-4 border-t border-[#1c1815]/10">
                                <Gavel className="h-5 w-5 text-[#9A6A2F] mb-2" />
                                <span className="font-serif text-2xl text-[#1c1815]">{stats.bidCount}</span>
                                <span className="text-[10px] font-bold uppercase tracking-widest text-[#746b62] mt-1">Lượt đặt giá</span>
                            </div>
                            <div className="flex flex-col items-center justify-center py-4 border-t border-[#1c1815]/10">
                                <TrendingUp className="h-5 w-5 text-[#9A6A2F] mb-2" />
                                <span className="font-serif text-2xl text-[#1c1815]">{stats.uplift}%</span>
                                <span className="text-[10px] font-bold uppercase tracking-widest text-[#746b62] mt-1">Tăng giá</span>
                            </div>
                        </div>

                        {/* Description */}
                        <div className="pt-4 border-t border-[#1c1815]/10">
                            <h3 className="text-sm font-bold uppercase tracking-widest text-[#9A6A2F] mb-6">
                                Thông tin vật phẩm
                            </h3>
                            <div className="prose prose-stone max-w-none text-[#1c1815]/80 leading-relaxed whitespace-pre-line text-sm sm:text-base">
                                {auction.description || 'Chưa có thông tin mô tả chi tiết cho vật phẩm này.'}
                            </div>
                        </div>
                    </div>

                    {/* Right Column - Bidding & Specs (Span 5) */}
                    <div className="lg:col-span-5 flex flex-col gap-6">
                        
                        {/* Action Panel */}
                        <Card className="bg-[#fffdf8] border-[#1c1815]/10 p-6 sm:p-8 shadow-[0_12px_40px_rgba(28,24,21,0.06)]">
                            <div className="flex items-center justify-between mb-4 border-b border-[#1c1815]/10 pb-4">
                                <span className="text-xs font-bold uppercase tracking-widest text-[#746b62]">Giá hiện tại</span>
                                <span className="text-xs font-bold uppercase tracking-widest text-[#746b62]">Mức giá tốt nhất</span>
                            </div>
                            
                            <div className="flex items-baseline gap-2 mb-8 justify-center">
                                <span className="font-serif text-5xl sm:text-6xl font-medium text-[#1c1815]">{money(currentPrice)}</span>
                                <span className="text-xl font-medium text-[#9A6A2F] underline decoration-[#9A6A2F]/30 underline-offset-4">đ</span>
                            </div>

                            {/* Countdown */}
                            <div className="mb-8 flex flex-col items-center">
                                <div className="flex items-center gap-2 text-sm font-semibold text-[#9A6A2F] mb-4">
                                    <Clock3 className="h-4 w-4" /> 
                                    {['PENDING', 'APPROVED'].includes(auction.status) ? 'Bắt đầu sau' : 'Kết thúc sau'}
                                </div>
                                {parts ? (
                                    <div className="flex gap-3 sm:gap-4 w-full justify-center">
                                        {['Ngày', 'Giờ', 'Phút', 'Giây'].map((label, i) => (
                                            <div key={label} className="flex flex-col items-center justify-center bg-[#f2ece2] rounded-lg w-16 h-16 sm:w-20 sm:h-20 border border-[#1c1815]/5">
                                                <span className="font-mono text-2xl sm:text-3xl font-bold text-[#1c1815] mb-1">{parts[i]}</span>
                                                <span className="text-[9px] sm:text-[10px] uppercase tracking-wider text-[#746b62] font-bold">{label}</span>
                                            </div>
                                        ))}
                                    </div>
                                ) : (
                                    <p className="font-mono text-2xl font-bold text-[#1c1815] bg-[#f2ece2] px-6 py-3 rounded-lg">{timeLeft}</p>
                                )}
                            </div>

                            {/* Bidding Controls */}
                            {isOwner ? (
                                <div className="p-4 bg-amber-50 border border-amber-200 rounded-xl text-amber-800 text-sm flex items-center justify-center gap-2 text-center font-medium">
                                    <Info className="h-4 w-4 shrink-0" />
                                    Bạn là người bán của phiên đấu giá này.
                                </div>
                            ) : isLeading ? (
                                <div className="p-4 bg-[#9A6A2F]/10 border border-[#9A6A2F]/20 rounded-xl text-[#9A6A2F] text-sm flex items-center justify-center gap-2 text-center font-bold">
                                    <Award className="h-5 w-5 shrink-0" />
                                    Tuyệt vời! Bạn đang dẫn đầu phiên này.
                                </div>
                            ) : isActive ? (
                                <div className="flex flex-col gap-4">
                                    <div className="flex justify-between text-[11px] font-bold uppercase tracking-wider text-[#746b62] px-1">
                                        <span>Bước giá: {money(stepPrice)} đ</span>
                                        <span>Tối thiểu: {money(minBid)} đ</span>
                                    </div>
                                    <div className="flex items-center h-14 bg-white rounded-xl overflow-hidden border border-[#1c1815]/20 shadow-inner transition-colors focus-within:border-[#1c1815]">
                                        <button onClick={() => setBidAmount(prev => Math.max(minBid, prev - stepPrice))} className="h-full px-5 text-[#1c1815]/60 hover:text-[#1c1815] hover:bg-black/5 transition-colors">
                                            <Minus className="h-4 w-4" />
                                        </button>
                                        <input 
                                            type="number" 
                                            value={bidAmount} 
                                            onChange={e => setBidAmount(Number(e.target.value))}
                                            className="w-full h-full bg-transparent text-center font-mono text-xl font-bold text-[#1c1815] focus:outline-none"
                                        />
                                        <button onClick={() => setBidAmount(prev => prev + stepPrice)} className="h-full px-5 text-[#1c1815]/60 hover:text-[#1c1815] hover:bg-black/5 transition-colors">
                                            <Plus className="h-4 w-4" />
                                        </button>
                                    </div>
                                    {errorMsg && (
                                        <p className="flex items-center gap-1.5 text-xs font-semibold text-red-600 bg-red-50 p-3 rounded-lg">
                                            <Info className="h-4 w-4 shrink-0" /> {errorMsg}
                                        </p>
                                    )}
                                    <Button onClick={handlePlaceBid} size="lg" className="w-full py-4 text-sm uppercase tracking-widest font-bold bg-[#1c1815] text-[#fffdf8] hover:bg-black hover:shadow-[0_8px_20px_rgba(28,24,21,0.2)] border-none">
                                        Ra giá ngay
                                    </Button>
                                </div>
                            ) : (
                                <div className="p-4 bg-black/5 border border-black/10 rounded-xl text-[#746b62] text-sm text-center font-medium">
                                    {['PENDING', 'APPROVED'].includes(auction.status) ? 'Phiên đấu giá chưa bắt đầu' : 'Phiên đấu giá đã khép lại'}
                                </div>
                            )}
                        </Card>

                        {/* Auction Specs & Info Box */}
                        <Card className="bg-transparent border border-[#1c1815]/10 p-6 sm:p-8 rounded-xl">
                            <h3 className="text-xs font-bold uppercase tracking-widest text-[#9A6A2F] mb-6">
                                Thông số chi tiết
                            </h3>
                            <div className="space-y-4">
                                <div className="flex justify-between items-center pb-4 border-b border-[#1c1815]/5">
                                    <span className="text-sm font-medium text-[#746b62]">Giá khởi điểm</span>
                                    <span className="font-bold text-[#1c1815]">{money(auction.startPrice != null ? auction.startPrice : auction.start_price)} đ</span>
                                </div>
                                <div className="flex justify-between items-center pb-4 border-b border-[#1c1815]/5">
                                    <span className="text-sm font-medium text-[#746b62]">Bước giá</span>
                                    <span className="font-bold text-[#9A6A2F]">{money(auction.stepPrice != null ? auction.stepPrice : auction.step_price)} đ</span>
                                </div>
                                <div className="flex justify-between items-center">
                                    <span className="text-sm font-medium text-[#746b62]">Tiền cọc yêu cầu</span>
                                    <span className="font-bold text-[#1c1815]">{money(auction.depositAmount != null ? auction.depositAmount : auction.deposit_amount)} đ</span>
                                </div>
                            </div>
                        </Card>

                        {/* Bid History */}
                        <div className="pt-4">
                            <div className="flex items-center justify-between mb-6">
                                <h3 className="text-sm font-bold uppercase tracking-widest text-[#1c1815]">
                                    Lịch sử đấu giá
                                </h3>
                                {isActive && <span className="flex items-center gap-1.5 text-xs text-red-500 font-bold bg-red-50 px-2 py-1 rounded-full"><Radio className="h-3 w-3 animate-pulse" /> LIVE</span>}
                            </div>
                            
                            <div className="space-y-3">
                                {bids.length === 0 ? (
                                    <p className="text-sm text-[#746b62] italic text-center py-8 bg-white/50 rounded-xl border border-dashed border-[#1c1815]/10">
                                        Chưa có lượt đặt giá nào.
                                    </p>
                                ) : (
                                    bids.slice(0, 8).map((bid, idx) => {
                                        const startPrice = auction.startPrice != null ? auction.startPrice : auction.start_price;
                                        const bidAmount = bid.bidAmount != null ? bid.bidAmount : bid.bid_amount;
                                        const prevAmount = bids[idx + 1] ? (bids[idx + 1].bidAmount != null ? bids[idx + 1].bidAmount : bids[idx + 1].bid_amount) : startPrice;
                                        const inc = bidAmount - prevAmount;
                                        const bidderName = bid.bidderName || bid.bidder_name || 'Người tham gia';
                                        
                                        return (
                                            <div key={bid.id} className={`flex items-center justify-between p-4 rounded-xl transition-colors ${idx === 0 ? 'bg-[#fffdf8] border border-[#9A6A2F]/30 shadow-[0_4px_20px_rgba(154,106,47,0.08)]' : 'bg-transparent border border-[#1c1815]/5 hover:bg-[#fffdf8]'}`}>
                                                <div className="flex items-center gap-3 sm:gap-4">
                                                    <div className={`w-10 h-10 rounded-full flex items-center justify-center text-sm font-bold shrink-0 ${idx === 0 ? 'bg-[#1c1815] text-[#fffdf8]' : 'bg-[#e8e2d5] text-[#1c1815]/70'}`}>
                                                        {bidderName.charAt(0).toUpperCase()}
                                                    </div>
                                                    <div>
                                                        <div className="flex items-center gap-2 mb-0.5">
                                                            <span className={`text-sm font-bold ${idx === 0 ? 'text-[#1c1815]' : 'text-[#1c1815]/80'}`}>
                                                                {bidderName}
                                                            </span>
                                                            {idx === 0 && <span className="text-[9px] font-bold uppercase tracking-widest bg-[#d5b47a] text-white px-2 py-0.5 rounded-sm">Dẫn đầu</span>}
                                                        </div>
                                                        <span className="text-[11px] text-[#746b62] font-medium">
                                                            {new Date(bid.bidTime || bid.bid_time).toLocaleTimeString('vi-VN')}
                                                        </span>
                                                    </div>
                                                </div>
                                                <div className="text-right">
                                                    <div className="font-bold text-[#1c1815] sm:text-lg">{money(bidAmount)} đ</div>
                                                    {inc > 0 && <div className="text-[10px] sm:text-[11px] font-bold text-[#9A6A2F] tracking-wide">+{money(inc)} đ</div>}
                                                </div>
                                            </div>
                                        );
                                    })
                                )}
                            </div>
                        </div>

                    </div>
                </div>
            </div>
        </div>
    );
}
