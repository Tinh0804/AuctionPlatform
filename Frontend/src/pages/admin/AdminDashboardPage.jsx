import React, { useEffect, useState } from 'react';
import { getOverviewStats } from '@/features/admin/api';
import { Users, Scale, ShoppingBag, AlertTriangle, TrendingUp, DollarSign } from 'lucide-react';
import { AreaChart, Area, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from 'recharts';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';

export default function AdminDashboardPage() {
    const [overview, setOverview] = useState({
        totalUsers: 0,
        totalAuctions: 0,
        totalOrders: 0,
        totalDisputes: 0,
        totalRevenue: 0
    });
    const [chartData, setChartData] = useState([]);
    const [loading, setLoading] = useState(true);
    const [period, setPeriod] = useState('week');

    useEffect(() => {
        const fetchStats = async () => {
            try {
                const overviewRes = await getOverviewStats(period);
                
                if (overviewRes.result) {
                    setOverview({
                        totalUsers: overviewRes.result.totalUsers,
                        totalAuctions: overviewRes.result.totalAuctions,
                        totalOrders: overviewRes.result.totalOrders,
                        totalDisputes: overviewRes.result.totalDisputes,
                        totalRevenue: overviewRes.result.totalRevenue,
                    });
                    setChartData(overviewRes.result.chartData || []);
                }
            } catch (error) {
                console.error("Failed to fetch dashboard stats", error);
            } finally {
                setLoading(false);
            }
        };

        fetchStats();
    }, [period]);

    const statCards = [
        { title: 'Tổng người dùng', value: overview.totalUsers, icon: Users, color: 'text-[#746b62]', bg: 'bg-[#f2ece2]' },
        { title: 'Tổng phiên đấu giá', value: overview.totalAuctions, icon: Scale, color: 'text-[#9A6A2F]', bg: 'bg-[#9A6A2F]/10' },
        { title: 'Tổng đơn hàng', value: overview.totalOrders, icon: ShoppingBag, color: 'text-[#1c1815]', bg: 'bg-[#1c1815]/10' },
        { title: 'Khiếu nại', value: overview.totalDisputes, icon: AlertTriangle, color: 'text-red-700', bg: 'bg-red-50' },
    ];

    const formatCurrency = (value) => {
        return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(value);
    };

    if (loading) {
        return <div className="flex items-center justify-center h-full"><span className="loading loading-spinner text-[#111111] loading-lg"></span></div>;
    }

    return (
        <div className="space-y-6">
            {/* Top Stats */}
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
                {statCards.map((stat, idx) => (
                    <Card key={idx} hoverable className="flex items-center justify-between p-6 bg-[#fffdf8]">
                        <div>
                            <p className="text-[10px] font-bold uppercase tracking-[0.16em] text-[#746b62] mb-2">{stat.title}</p>
                            <h3 className="text-3xl font-serif text-[#1c1815]">{stat.value.toLocaleString('vi-VN')}</h3>
                        </div>
                        <div className={`w-12 h-12 rounded-full ${stat.bg} ${stat.color} flex items-center justify-center`}>
                            <stat.icon className="h-5 w-5" />
                        </div>
                    </Card>
                ))}
            </div>

            <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                {/* Revenue Chart */}
                <Card className="lg:col-span-2 bg-[#fffdf8]">
                    <div className="flex items-center justify-between mb-8">
                        <div>
                            <h3 className="text-xl font-serif text-[#1c1815]">Doanh thu theo thời gian</h3>
                            <p className="text-sm text-[#746b62] mt-1">Thống kê doanh thu từ phí nền tảng</p>
                        </div>
                        <div className="flex items-center gap-4">
                            <select 
                                className="input-luxury !w-auto !py-2 !text-xs !font-bold"
                                value={period}
                                onChange={(e) => setPeriod(e.target.value)}
                            >
                                <option value="week">7 ngày qua</option>
                                <option value="month">30 ngày qua</option>
                                <option value="year">12 tháng qua</option>
                            </select>
                            <div className="flex items-center gap-2 px-3 py-2 bg-[#9A6A2F]/10 text-[#9A6A2F] rounded-lg font-bold text-xs">
                                <TrendingUp className="h-4 w-4" />
                                <span>Tăng trưởng</span>
                            </div>
                        </div>
                    </div>
                    
                    <div className="h-80 w-full">
                        {chartData.length > 0 ? (
                            <ResponsiveContainer width="100%" height="100%">
                                <AreaChart data={chartData} margin={{ top: 10, right: 10, left: 0, bottom: 0 }}>
                                    <defs>
                                        <linearGradient id="colorRevenue" x1="0" y1="0" x2="0" y2="1">
                                            <stop offset="5%" stopColor="#1c1815" stopOpacity={0.15}/>
                                            <stop offset="95%" stopColor="#1c1815" stopOpacity={0}/>
                                        </linearGradient>
                                    </defs>
                                    <XAxis 
                                        dataKey="date" 
                                        axisLine={false}
                                        tickLine={false}
                                        tick={{ fill: '#746b62', fontSize: 11, fontWeight: 'bold' }}
                                        dy={10}
                                    />
                                    <YAxis 
                                        axisLine={false}
                                        tickLine={false}
                                        tick={{ fill: '#746b62', fontSize: 11, fontWeight: 'bold' }}
                                        tickFormatter={(value) => `${(value / 1000000).toFixed(0)}M`}
                                        dx={-10}
                                    />
                                    <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#1c1815" strokeOpacity={0.06} />
                                    <Tooltip 
                                        contentStyle={{ borderRadius: '12px', border: '1px solid rgba(28,24,21,0.1)', boxShadow: '0 12px 38px rgba(28,24,21,0.05)', backgroundColor: '#fffdf8' }}
                                        formatter={(value) => [formatCurrency(value), 'Doanh thu']}
                                        labelStyle={{ color: '#746b62', marginBottom: '4px', fontSize: '12px', fontWeight: 'bold' }}
                                        itemStyle={{ color: '#1c1815', fontWeight: 'bold' }}
                                    />
                                    <Area type="monotone" dataKey="revenue" stroke="#1c1815" strokeWidth={3} fillOpacity={1} fill="url(#colorRevenue)" />
                                </AreaChart>
                            </ResponsiveContainer>
                        ) : (
                            <div className="h-full flex items-center justify-center text-[#746b62] text-sm">
                                Chưa có dữ liệu doanh thu
                            </div>
                        )}
                    </div>
                </Card>

                {/* Total Revenue Summary */}
                <Card className="bg-[#1c1815] text-[#faf7f1] flex flex-col justify-between relative overflow-hidden border-none shadow-2xl">
                    <div className="absolute top-0 right-0 p-8 opacity-[0.03] pointer-events-none">
                        <DollarSign className="w-48 h-48" />
                    </div>
                    <div className="relative z-10">
                        <h3 className="text-[10px] font-bold uppercase tracking-[0.16em] text-[#d8d1c9] mb-3">Tổng doanh thu nền tảng</h3>
                        <p className="text-4xl font-serif text-white">
                            {formatCurrency(overview.totalRevenue)}
                        </p>
                    </div>
                    
                    <div className="mt-10 space-y-5 relative z-10">
                        <div className="bg-white/5 border border-white/10 rounded-2xl p-5 backdrop-blur-md">
                            <p className="text-[10px] font-bold uppercase tracking-[0.1em] text-[#d8d1c9]">Trung bình ({period === 'year' ? '12 tháng' : period === 'month' ? '30 ngày' : '7 ngày'})</p>
                            <p className="text-2xl font-serif text-white mt-2">
                                {chartData.length > 0 
                                    ? formatCurrency(chartData.reduce((acc, curr) => acc + curr.revenue, 0) / chartData.length)
                                    : '0 đ'}
                            </p>
                        </div>
                        <Button className="w-full bg-[#faf7f1] text-[#1c1815] hover:bg-[#d8d1c9]">
                            Xuất báo cáo
                        </Button>
                    </div>
                </Card>
            </div>
        </div>
    );
}
