import { Headphones } from 'lucide-react';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';

export default function SupportPage() {
    return (
        <Card className="p-12 text-center min-h-[400px] flex flex-col items-center justify-center bg-[#fffdf8]">
            <div className="w-20 h-20 bg-[#f2ece2] rounded-2xl flex items-center justify-center mb-6">
                <Headphones className="w-10 h-10 text-[#1c1815]" />
            </div>
            <h3 className="font-serif text-3xl text-[#1c1815] mb-4">Trung Tâm Hỗ Trợ</h3>
            <p className="text-[#746b62] max-w-md mx-auto mb-8">Bạn có gặp vấn đề gì không? Xin vui lòng liên hệ bộ phận hỗ trợ khách hàng thông qua Hotline hoặc Email để được giải quyết nhanh nhất.</p>
            <div className="flex gap-4">
                <a href="mailto:support@thecurator.vn">
                    <Button variant="primary">Gửi Email</Button>
                </a>
                <a href="tel:19001234">
                    <Button variant="outline">Gọi 1900 1234</Button>
                </a>
            </div>
        </Card>
    );
}
