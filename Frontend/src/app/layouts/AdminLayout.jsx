import React, { useEffect } from 'react';
import { Outlet, useNavigate, useLocation, Link } from 'react-router-dom';
import useAuthStore from '@/shared/store/useAuthStore';
import { LayoutDashboard, Users, ShoppingBag, FolderOpen, Scale, Bell, LogOut } from 'lucide-react';
export default function AdminLayout() {
    const { user, logout } = useAuthStore();
    const navigate = useNavigate();
    const location = useLocation();

    if (!user) return null;

    const navItems = [
        { name: 'Dashboard', path: '/admin', icon: LayoutDashboard },
        { name: 'Người dùng', path: '/admin/users', icon: Users },
        { name: 'Phiên đấu giá', path: '/admin/auctions', icon: Scale },
        { name: 'Danh mục', path: '/admin/categories', icon: FolderOpen },
        { name: 'Đơn hàng', path: '/admin/orders', icon: ShoppingBag },
        { name: 'Khiếu nại', path: '/admin/disputes', icon: Scale },
        { name: 'Thông báo', path: '/admin/notifications', icon: Bell },
    ];

    const handleLogout = () => {
        logout();
        navigate('/login');
    };

    return (
        <div className="flex h-screen bg-[#F8F1E6] text-[#2F2418]">
            {/* Sidebar */}
            <div className="w-64 bg-[#fbfaf7] border-r border-[#1c1815]/10 flex flex-col">
                <div className="h-[72px] flex items-center px-6 border-b border-[#1c1815]/10">
                    <span className="text-xl font-bold tracking-widest text-[#1c1815]">AUCTION<span className="text-[#9A6A2F]">ADMIN</span></span>
                </div>
                <nav className="flex-1 overflow-y-auto py-4">
                    <ul className="space-y-1 px-3">
                        {navItems.map(item => {
                            const Icon = item.icon;
                            const isActive = location.pathname === item.path || (item.path !== '/admin' && location.pathname.startsWith(item.path));
                            return (
                                <li key={item.path}>
                                    <Link
                                        to={item.path}
                                        className={`flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-bold uppercase tracking-wider transition-colors ${
                                            isActive 
                                                ? 'bg-[#1c1815]/10 text-[#1c1815]' 
                                                : 'text-[#1c1815]/60 hover:bg-[#1c1815]/5 hover:text-[#1c1815]'
                                        }`}
                                    >
                                        <Icon className={`h-5 w-5 ${isActive ? 'text-[#1c1815]' : 'text-[#1c1815]/40'}`} />
                                        {item.name}
                                    </Link>
                                </li>
                            );
                        })}
                    </ul>
                </nav>
                <div className="p-4 border-t border-[#1c1815]/10">
                    <button
                        onClick={handleLogout}
                        className="flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-bold uppercase tracking-wider text-red-600 hover:bg-red-50 w-full transition-colors"
                    >
                        <LogOut className="h-5 w-5" />
                        Đăng xuất
                    </button>
                </div>
            </div>

            {/* Main Content */}
            <div className="flex-1 flex flex-col overflow-hidden">
                <header className="h-[72px] bg-[#fbfaf7] border-b border-[#1c1815]/10 flex items-center justify-between px-6 shadow-sm">
                    <h1 className="text-lg font-bold uppercase tracking-widest text-[#1c1815]">
                        {navItems.find(i => location.pathname === i.path || (i.path !== '/admin' && location.pathname.startsWith(i.path)))?.name || 'Admin'}
                    </h1>
                    <div className="flex items-center gap-4">
                        <div className="flex items-center gap-3">
                            <div className="w-10 h-10 rounded-full border border-[#9A6A2F]/20 bg-[#9A6A2F]/10 flex items-center justify-center text-sm font-bold text-[#1c1815]">
                                {user.name?.charAt(0) || 'A'}
                            </div>
                            <span className="text-sm font-bold text-[#1c1815]">{user.name || 'Admin'}</span>
                        </div>
                    </div>
                </header>
                <main className="flex-1 overflow-y-auto p-8">
                    <Outlet />
                </main>
            </div>
        </div>
    );
}
