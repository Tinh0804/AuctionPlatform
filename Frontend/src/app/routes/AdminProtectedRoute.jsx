import React from 'react';
import { Navigate, Outlet } from 'react-router-dom';
import useAuthStore from '@/shared/store/useAuthStore';

const AdminProtectedRoute = ({ children }) => {
    const { token, user, isHydrating } = useAuthStore();

    if (!token) {
        return <Navigate to="/admin/login" replace />;
    }

    // Wait for /users/my-info session hydration on page reload before checking ADMIN role
    if (isHydrating || !user) {
        return (
            <div className="min-h-screen flex items-center justify-center bg-[#f6f1e8] text-[#1c1815] text-sm font-medium">
                Đang xác thực phiên quản trị...
            </div>
        );
    }

    const role = user?.account?.role?.name
        || user?.account?.role
        || user?.role?.name
        || user?.role;
    if (role !== 'ADMIN') {
        return <Navigate to="/" replace />;
    }

    return children ? children : <Outlet />;
};

export default AdminProtectedRoute;
