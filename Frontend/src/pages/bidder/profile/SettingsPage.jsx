import { Settings } from 'lucide-react';
import { Card } from '@/shared/ui/Card';

export default function SettingsPage() {
    return (
        <Card className="p-12 text-center min-h-[400px] flex flex-col items-center justify-center bg-[#fffdf8]">
            <div className="w-20 h-20 bg-[#f2ece2] rounded-2xl flex items-center justify-center mb-6">
                <Settings className="w-10 h-10 text-[#1c1815] animate-spin-slow" />
            </div>
            <h3 className="font-serif text-3xl text-[#1c1815] mb-4">Cài Đặt Hệ Thống</h3>
            <p className="text-[#746b62] max-w-md">Tính năng đang được phát triển. Bạn sẽ có thể thay đổi giao diện sáng tối, nhận thông báo, và ngôn ngữ tại đây.</p>
        </Card>
    );
}
