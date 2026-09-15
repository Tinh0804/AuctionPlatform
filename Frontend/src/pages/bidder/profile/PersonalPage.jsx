import { useState } from 'react';
import { useOutletContext, useNavigate } from 'react-router-dom';
import { User as UserIcon, ShieldCheck, Edit3, MapPin, Plus } from 'lucide-react';
import EditProfileModal from '../components/EditProfileModal';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';

export default function PersonalPage() {
    const { profile, fetchProfile } = useOutletContext();
    const navigate = useNavigate();
    const [showEditProfileModal, setShowEditProfileModal] = useState(false);

    const StatusBadge = ({ status }) => {
        const colors = {
            'PENDING': 'bg-black/5 text-[#746b62] border-black/10',
            'COMPLETED': 'bg-emerald-50 text-emerald-700 border-emerald-200',
        };
        const label = status === 'COMPLETED' ? 'Đã xác thực' : 'Chưa xác thực';
        return (
            <span className={`text-[10px] uppercase tracking-[0.1em] font-bold px-3 py-1.5 border rounded-full ${colors[status] || colors.PENDING}`}>
                {label}
            </span>
        );
    };

    return (
        <div className="space-y-6 animate-fade-in">
            <Card className="bg-[#fffdf8] p-8">
                <div className="flex items-center justify-between mb-8 pb-4 border-b border-[#1c1815]/10">
                    <h3 className="font-serif text-2xl text-[#1c1815] flex items-center gap-3">
                        <UserIcon className="w-6 h-6 text-[#9A6A2F]" /> Thông Tin Cá Nhân
                    </h3>
                    <Button onClick={() => setShowEditProfileModal(true)} variant="outline" className="gap-2 text-xs py-2 px-4 border-[#1c1815]/20 hover:bg-[#f2ece2]">
                        <Edit3 className="w-4 h-4" /> Cập nhật
                    </Button>
                </div>
                
                <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
                    <div>
                        <p className="text-[10px] text-[#746b62] font-bold uppercase tracking-[0.15em] mb-1.5">Họ và tên</p>
                        <p className="text-[#1c1815] font-serif text-lg">{profile.name || profile.full_name}</p>
                    </div>
                    <div>
                        <p className="text-[10px] text-[#746b62] font-bold uppercase tracking-[0.15em] mb-1.5">Email</p>
                        <p className="text-[#1c1815] font-serif text-lg">{profile.email}</p>
                    </div>
                    <div>
                        <p className="text-[10px] text-[#746b62] font-bold uppercase tracking-[0.15em] mb-1.5">Số điện thoại</p>
                        <p className="text-[#1c1815] font-serif text-lg">{profile.phone || profile.phone_number || 'Chưa cập nhật'}</p>
                    </div>
                    <div>
                        <p className="text-[10px] text-[#746b62] font-bold uppercase tracking-[0.15em] mb-1.5">Ngày sinh</p>
                        <p className="text-[#1c1815] font-serif text-lg">{profile.dob || 'Chưa cập nhật'}</p>
                    </div>
                </div>
            </Card>

            <Card className="bg-[#fffdf8] p-8">
                <div className="flex items-center justify-between mb-8 pb-4 border-b border-[#1c1815]/10">
                    <h3 className="font-serif text-2xl text-[#1c1815] flex items-center gap-3">
                        <MapPin className="w-6 h-6 text-[#9A6A2F]" /> Sổ Địa Chỉ
                    </h3>
                    <Button onClick={() => setShowEditProfileModal(true)} variant="outline" className="gap-2 text-xs py-2 px-4 border-[#1c1815]/20 hover:bg-[#f2ece2]">
                        <Plus className="w-4 h-4" /> Thêm địa chỉ
                    </Button>
                </div>
                
                {profile?.addresses?.length > 0 ? (
                    <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                        {profile.addresses.map((addr) => (
                            <div key={addr.id} className={`p-5 bg-[#f2ece2] rounded-xl relative ${addr.isDefault ? 'border border-[#9A6A2F]/50 shadow-sm' : 'border border-transparent'}`}>
                                {addr.isDefault && (
                                    <span className="absolute top-4 right-4 bg-[#9A6A2F]/10 text-[#9A6A2F] px-2 py-0.5 text-[10px] font-bold uppercase tracking-[0.1em] rounded">
                                        Mặc định
                                    </span>
                                )}
                                <p className="font-serif text-[#1c1815] text-lg mb-1 pr-16">{addr.addressLine}</p>
                                <p className="text-sm text-[#746b62] leading-relaxed">
                                    {addr.ward}, {addr.district}, {addr.city}
                                </p>
                            </div>
                        ))}
                    </div>
                ) : (
                    <div className="text-center py-10 bg-[#f2ece2]/50 rounded-xl">
                        <p className="text-sm text-[#746b62] mb-4">Bạn chưa thêm địa chỉ nào.</p>
                        <Button onClick={() => setShowEditProfileModal(true)} variant="primary" className="text-xs">
                            Thêm địa chỉ ngay
                        </Button>
                    </div>
                )}
            </Card>

            <Card className="bg-[#fffdf8] p-8">
                <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 mb-4">
                    <h3 className="font-serif text-2xl text-[#1c1815] flex items-center gap-3">
                        <ShieldCheck className="w-6 h-6 text-[#9A6A2F]" /> Xác thực danh tính (eKYC)
                    </h3>
                    <StatusBadge status={(profile.verificationStatus || profile.verification_status) === 'VERIFIED' ? 'COMPLETED' : 'PENDING'} />
                </div>
                <p className="text-sm text-[#746b62] mb-8">
                    Xác thực danh tính bằng CCCD để mở khóa các tính năng tạo phiên đấu giá và đặt giá.
                </p>
                
                {(profile.verificationStatus || profile.verification_status) !== 'VERIFIED' && (
                    <Button onClick={() => navigate('/ekyc')} variant="primary" className="w-full md:w-auto">
                        Tiến hành xác thực ngay
                    </Button>
                )}
            </Card>

            {showEditProfileModal && (
                <EditProfileModal 
                    profile={profile} 
                    onClose={() => setShowEditProfileModal(false)} 
                    onSuccess={fetchProfile}
                />
            )}
        </div>
    );
}
