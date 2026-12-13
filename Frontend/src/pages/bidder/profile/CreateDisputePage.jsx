import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { AlertCircle, Upload, X, ArrowLeft } from 'lucide-react';
import apiClient from '@/shared/api/apiClient';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';

export default function CreateDisputePage() {
    const { orderId } = useParams();
    const navigate = useNavigate();
    const [order, setOrder] = useState(null);
    const [loading, setLoading] = useState(true);
    const [submitting, setSubmitting] = useState(false);

    const [reason, setReason] = useState('');
    const [description, setDescription] = useState('');
    const [files, setFiles] = useState([]);
    const [previews, setPreviews] = useState([]);

    useEffect(() => {
        apiClient.get(`/orders/${orderId}`)
            .then(res => {
                setOrder(res.data);
                setLoading(false);
            })
            .catch(err => {
                console.error(err);
                alert("Không thể tải thông tin đơn hàng");
                navigate(-1);
            });
    }, [orderId, navigate]);

    const handleFileChange = (e) => {
        const selectedFiles = Array.from(e.target.files);
        if (files.length + selectedFiles.length > 5) {
            alert("Chỉ được upload tối đa 5 ảnh.");
            return;
        }

        const newFiles = [...files, ...selectedFiles];
        setFiles(newFiles);

        // Generate previews
        const newPreviews = selectedFiles.map(file => URL.createObjectURL(file));
        setPreviews([...previews, ...newPreviews]);
    };

    const removeFile = (index) => {
        const newFiles = files.filter((_, i) => i !== index);
        const newPreviews = previews.filter((_, i) => i !== index);
        URL.revokeObjectURL(previews[index]); // free memory
        setFiles(newFiles);
        setPreviews(newPreviews);
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        if (!reason) {
            alert("Vui lòng chọn lý do khiếu nại");
            return;
        }

        setSubmitting(true);
        const formData = new FormData();
        formData.append('orderId', orderId);
        formData.append('reason', reason);
        formData.append('description', description);
        files.forEach(file => {
            formData.append('files', file);
        });

        try {
            await apiClient.post('/disputes', formData, {
                headers: { 'Content-Type': 'multipart/form-data' }
            });
            alert("Đã gửi khiếu nại thành công. Ban quản trị sẽ xem xét sớm nhất.");
            navigate('/bidder/profile/orders?sub=purchases');
        } catch (error) {
            alert(error.response?.data?.detail || error.response?.data?.message || "Lỗi gửi khiếu nại");
        } finally {
            setSubmitting(false);
        }
    };

    if (loading) return <div className="p-8 text-center text-[#2F2418]/60">Đang tải...</div>;

    return (
        <div className="max-w-3xl mx-auto py-12 px-4">
            <button onClick={() => navigate(-1)} className="flex items-center gap-2 text-[#746b62] mb-6 hover:text-[#1c1815] transition-colors font-medium">
                <ArrowLeft className="w-4 h-4" /> Quay lại
            </button>
            
            <Card className="p-8 bg-[#fffdf8]">
                <h1 className="font-serif text-3xl text-[#1c1815] mb-6 flex items-center gap-3">
                    <div className="w-10 h-10 bg-orange-50 rounded-xl flex items-center justify-center">
                        <AlertCircle className="w-6 h-6 text-orange-600" />
                    </div>
                    Yêu cầu khiếu nại
                </h1>
                
                <div className="bg-[#f2ece2]/30 p-5 rounded-xl border border-[#1c1815]/5 mb-8 flex gap-4">
                    {order?.productImageUrl && <img src={order.productImageUrl} alt="Product" className="w-16 h-16 object-cover rounded-lg border border-[#1c1815]/5" />}
                    <div className="flex flex-col justify-center">
                        <p className="font-serif font-bold text-lg text-[#1c1815]">{order?.productName || "Sản phẩm"}</p>
                        <p className="text-xs text-[#746b62]">Mã đơn: <span className="font-semibold text-[#1c1815]">{order?.trackingCode || orderId}</span></p>
                        <p className="text-sm font-bold text-[#1c1815] mt-1">{(order?.totalAmount || 0).toLocaleString('vi-VN')} đ</p>
                    </div>
                </div>

                <form onSubmit={handleSubmit} className="space-y-6">
                    <div>
                        <label className="text-xs font-bold text-[#746b62] uppercase tracking-wider mb-2 block">Lý do khiếu nại *</label>
                        <select 
                            value={reason} 
                            onChange={(e) => setReason(e.target.value)}
                            className="w-full bg-white border border-[#1c1815]/10 rounded-xl px-4 py-3 text-sm text-[#1c1815] focus:outline-none focus:ring-2 focus:ring-[#1c1815]/20 focus:border-[#1c1815]/30 transition-all"
                            required
                        >
                            <option value="">-- Chọn lý do --</option>
                            <option value="Hàng không đúng mô tả">Hàng không đúng mô tả</option>
                            <option value="Hàng bị hư hỏng, vỡ">Hàng bị hư hỏng, vỡ</option>
                            <option value="Thiếu hàng / Không nhận được hàng">Thiếu hàng / Không nhận được hàng</option>
                            <option value="Hàng giả, nhái">Hàng giả, nhái</option>
                            <option value="Lý do khác">Lý do khác</option>
                        </select>
                    </div>

                    <div>
                        <label className="text-xs font-bold text-[#746b62] uppercase tracking-wider mb-2 block">Mô tả chi tiết</label>
                        <textarea 
                            rows="4" 
                            placeholder="Mô tả rõ vấn đề bạn gặp phải..."
                            value={description}
                            onChange={(e) => setDescription(e.target.value)}
                            className="w-full bg-white border border-[#1c1815]/10 rounded-xl px-4 py-3 text-sm text-[#1c1815] focus:outline-none focus:ring-2 focus:ring-[#1c1815]/20 focus:border-[#1c1815]/30 transition-all"
                        />
                    </div>

                    <div>
                        <label className="text-xs font-bold text-[#746b62] uppercase tracking-wider mb-2 block">Ảnh bằng chứng (Tối đa 5 ảnh)</label>
                        <div className="flex flex-wrap gap-4 mb-4">
                            {previews.map((preview, index) => (
                                <div key={index} className="relative w-24 h-24 border border-[#1c1815]/10 rounded-xl overflow-hidden group">
                                    <img src={preview} alt="preview" className="w-full h-full object-cover" />
                                    <button 
                                        type="button" 
                                        onClick={() => removeFile(index)}
                                        className="absolute top-2 right-2 bg-black/50 text-white rounded-full p-1 opacity-0 group-hover:opacity-100 transition-opacity hover:bg-red-500"
                                    >
                                        <X className="w-3 h-3" />
                                    </button>
                                </div>
                            ))}
                            {files.length < 5 && (
                                <label className="w-24 h-24 border-2 border-dashed border-[#1c1815]/20 rounded-xl flex flex-col items-center justify-center text-[#746b62] hover:bg-[#1c1815]/5 hover:text-[#1c1815] cursor-pointer transition-colors">
                                    <Upload className="w-5 h-5 mb-2" />
                                    <span className="text-xs font-medium">Tải ảnh</span>
                                    <input type="file" multiple accept="image/*" onChange={handleFileChange} className="hidden" />
                                </label>
                            )}
                        </div>
                        <p className="text-[11px] text-[#746b62]">Hỗ trợ JPG, PNG. Bằng chứng rõ ràng giúp quản trị viên phân xử chính xác hơn.</p>
                    </div>

                    <div className="pt-6 mt-6 border-t border-[#1c1815]/5">
                        <Button 
                            type="submit" 
                            disabled={submitting}
                            className="w-full py-4 text-sm bg-orange-600 hover:bg-orange-700 text-white border-transparent"
                        >
                            {submitting ? 'Đang gửi...' : 'Gửi Khiếu Nại'}
                        </Button>
                    </div>
                </form>
            </Card>
        </div>
    );
}
