import { useEffect, useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { LogOut, User as UserIcon, Award, Wallet as WalletIcon, Package, Headphones, Settings, Loader } from 'lucide-react';
import useAuthStore from '@/shared/store/useAuthStore';
import { getMyInfo } from '@/features/auth/api';
import { Card } from '@/shared/ui/Card';

export default function ProfileLayout() {
    const navigate = useNavigate();
    const { user: profile, setUser } = useAuthStore();
    const [loading, setLoading] = useState(!profile);

    const fetchProfile = () => {
        getMyInfo()
            .then(res => {
                setUser(res.result || res);
                setLoading(false);
            })
            .catch(() => { navigate('/login'); });
    };

    useEffect(() => {
        fetchProfile();
    }, [navigate, setUser]);

    const handleLogout = () => {
        useAuthStore.getState().logout();
        navigate('/login');
    };

    if (loading || !profile) return (
        <div className="min-h-screen flex items-center justify-center">
            <Loader className="w-8 h-8 text-[#9A6A2F] animate-spin" />
        </div>
    );

    return (
        <div className="min-h-screen bg-[#F8F1E6] -mx-4 md:-mx-6 px-4 md:px-6 py-10 relative">
            <div className="max-w-7xl mx-auto">
                {/* Page Header */}
                <div className="mb-10 border-l border-[#9A6A2F]/40 pl-5">
                    <p className="text-[#9A6A2F] text-xs font-semibold tracking-[0.28em] uppercase mb-3">Private Account</p>
                    <h1 className="font-serif text-4xl md:text-5xl text-[#2F2418]">Hồ Sơ Của Tôi</h1>
                </div>

                <div className="flex flex-col md:flex-row gap-8">
                    {/* Left Sidebar Navigation */}
                    <div className="w-full md:w-72 shrink-0 flex flex-col gap-6">
                        {/* Profile Card */}
                        <Card className="p-6 text-center bg-[#fffdf8]">
                            <div className="w-20 h-20 bg-[#f2ece2] flex items-center justify-center mx-auto mb-4 text-[#746b62] overflow-hidden rounded-full shadow-[inset_0_2px_10px_rgba(28,24,21,0.05)]">
                                {profile?.avatarImage ? (
                                    <img src={profile.avatarImage} alt="Avatar" className="w-full h-full object-cover" />
                                ) : (
                                    <UserIcon className="w-8 h-8 opacity-50" />
                                )}
                            </div>
                            <h2 className="font-serif text-2xl text-[#1c1815]">{profile.name || profile.full_name}</h2>
                            <p className="text-xs text-[#746b62] mb-5 tracking-[0.05em] uppercase">{profile.email}</p>
                            <div className="inline-flex items-center gap-1.5 bg-[#f2ece2] text-[#1c1815] px-4 py-2 text-xs font-bold rounded-full">
                                <Award className="w-4 h-4 text-[#9A6A2F]" /> Uy tín: {profile.reputationScore ?? profile.reputation_score ?? 100}/100
                            </div>
                        </Card>

                        {/* Navigation Menu */}
                        <Card className="!p-0 bg-[#fffdf8] overflow-hidden flex flex-col">
                            <NavLink to="/profile/personal" className={({ isActive }) => `flex items-center gap-3 px-6 py-4 text-sm transition-all border-l-2 ${isActive ? 'bg-[#f2ece2]/50 text-[#1c1815] font-bold border-[#1c1815]' : 'text-[#746b62] border-transparent hover:bg-[#f2ece2]/30 hover:text-[#1c1815]'}`}>
                                <UserIcon className="w-5 h-5" /> Hồ sơ cá nhân
                            </NavLink>
                            <NavLink to="/profile/wallet" className={({ isActive }) => `flex items-center gap-3 px-6 py-4 text-sm transition-all border-l-2 ${isActive ? 'bg-[#f2ece2]/50 text-[#1c1815] font-bold border-[#1c1815]' : 'text-[#746b62] border-transparent hover:bg-[#f2ece2]/30 hover:text-[#1c1815]'}`}>
                                <WalletIcon className="w-5 h-5" /> Ví của tôi
                            </NavLink>
                            <NavLink to="/profile/orders" className={({ isActive }) => `flex items-center gap-3 px-6 py-4 text-sm transition-all border-l-2 ${isActive ? 'bg-[#f2ece2]/50 text-[#1c1815] font-bold border-[#1c1815]' : 'text-[#746b62] border-transparent hover:bg-[#f2ece2]/30 hover:text-[#1c1815]'}`}>
                                <Package className="w-5 h-5" /> Quản lý Đơn hàng
                            </NavLink>
                            <NavLink to="/profile/support" className={({ isActive }) => `flex items-center gap-3 px-6 py-4 text-sm transition-all border-l-2 ${isActive ? 'bg-[#f2ece2]/50 text-[#1c1815] font-bold border-[#1c1815]' : 'text-[#746b62] border-transparent hover:bg-[#f2ece2]/30 hover:text-[#1c1815]'}`}>
                                <Headphones className="w-5 h-5" /> Trung tâm hỗ trợ
                            </NavLink>
                            <NavLink to="/profile/settings" className={({ isActive }) => `flex items-center gap-3 px-6 py-4 text-sm transition-all border-l-2 ${isActive ? 'bg-[#f2ece2]/50 text-[#1c1815] font-bold border-[#1c1815]' : 'text-[#746b62] border-transparent hover:bg-[#f2ece2]/30 hover:text-[#1c1815]'}`}>
                                <Settings className="w-5 h-5" /> Cài đặt hệ thống
                            </NavLink>
                        </Card>

                        {/* Admin Card */}
                        {(profile.account?.role?.name === 'ADMIN' || profile.is_admin) && (
                            <Card className="p-5 bg-[#1c1815] text-[#faf7f1] border-none shadow-2xl">
                                <h3 className="font-bold mb-3 flex items-center gap-2 text-sm uppercase tracking-[0.1em] text-[#d8d1c9]">
                                    <Settings className="w-4 h-4" /> Quản trị viên
                                </h3>
                                <button onClick={() => navigate('/admin/disputes')} className="w-full py-2.5 flex items-center justify-center gap-2 bg-[#faf7f1] text-[#1c1815] font-bold rounded hover:bg-[#d8d1c9] transition-colors text-xs">
                                    Mở bảng điều khiển
                                </button>
                            </Card>
                        )}

                        {/* Logout */}
                        <div className="mt-2">
                            <button onClick={handleLogout} className="w-full flex items-center justify-center gap-2 py-3 text-red-500 hover:bg-red-50 hover:border-red-100 text-sm font-bold transition-colors border border-transparent rounded-xl">
                                <LogOut className="w-4 h-4" /> Đăng xuất
                            </button>
                        </div>
                    </div>

                    {/* Right Content Area */}
                    <div className="flex-1">
                        {/* We pass fetchProfile so children can refresh the profile if they update something */}
                        <Outlet context={{ profile, fetchProfile }} />
                    </div>
                </div>
            </div>
        </div>
    );
}
