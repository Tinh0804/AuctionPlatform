import { TOKEN_KEY, REFRESH_TOKEN_KEY } from '@/config/constants';
import { useState, useEffect, useRef } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { ArrowLeft, Eye, EyeOff, LockKeyhole, User, ArrowRight } from 'lucide-react';
import gsap from 'gsap';
import { authApi } from '@/features/auth/api';
import useAuthStore from '@/shared/store/useAuthStore';

export default function Login() {
    const navigate = useNavigate();
    const [formData, setFormData] = useState({ username: '', password: '' });
    const [error, setError] = useState("");
    const [showPassword, setShowPassword] = useState(false);
    const [loading, setLoading] = useState(false);

    const containerRef = useRef(null);

    const handleChange = (e) => {
        setFormData({ ...formData, [e.target.name]: e.target.value });
        if (error) setError('');
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        setError("");
        setLoading(true);

        try {
            const res = await authApi.login({
                userName: formData.username,
                passWord: formData.password
            });

            const token = res.result?.token;
            const refreshToken = res.result?.refreshToken;
            const account = res.result?.account;

            if (token) {
                localStorage.setItem(TOKEN_KEY, token);
                if (refreshToken) {
                    localStorage.setItem(REFRESH_TOKEN_KEY, refreshToken);
                }

                useAuthStore.getState().setToken(token);

                try {
                    const myInfoRes = await authApi.getMyInfo();
                    useAuthStore.getState().setUser(myInfoRes.result || myInfoRes);
                } catch (err) {
                    useAuthStore.getState().setUser(account);
                }

                navigate('/profile');
            } else {
                setError("Đăng nhập thất bại. Vui lòng kiểm tra lại tài khoản.");
            }
        } catch (err) {
            setError(
                err.response?.data?.message ||
                err.response?.data?.detail ||
                "Tên đăng nhập hoặc mật khẩu không chính xác"
            );
        } finally {
            setLoading(false);
        }
    };

    const loginWith = (provider) => {
        const isGoogle = provider === 'google';
        const clientId = import.meta.env[isGoogle ? 'VITE_GOOGLE_CLIENT_ID' : 'VITE_FACEBOOK_APP_ID'];
        const redirectUri = `${window.location.origin}/oauth2/callback/${provider}`;
        const base = isGoogle
          ? 'https://accounts.google.com/o/oauth2/v2/auth'
          : 'https://www.facebook.com/v20.0/dialog/oauth';
        const scope = isGoogle ? 'email%20profile' : 'public_profile,email';
        window.location.href = `${base}?client_id=${clientId}&redirect_uri=${encodeURIComponent(redirectUri)}&response_type=code&scope=${scope}`;
    };

    useEffect(() => {
        const ctx = gsap.context(() => {
            // Stagger for Bento Gallery
            gsap.fromTo('.gallery-item',
                { opacity: 0, y: 50, scale: 0.98 },
                { opacity: 1, y: 0, scale: 1, duration: 1.4, ease: "power4.out", stagger: 0.15 }
            );

            // Stagger for Form Elements
            gsap.fromTo('.form-element',
                { opacity: 0, x: 20 },
                { opacity: 1, x: 0, duration: 1.2, ease: "power3.out", stagger: 0.1, delay: 0.3 }
            );

            // Subtle parallax pan for images
            gsap.to('.gallery-image-pan', {
                y: "-8%",
                duration: 15,
                ease: "sine.inOut",
                yoyo: true,
                repeat: -1
            });

            // Floating badge animation
            gsap.to('.floating-badge', {
                y: -10,
                duration: 4,
                ease: "sine.inOut",
                yoyo: true,
                repeat: -1
            });
        }, containerRef);
        return () => ctx.revert();
    }, []);

    return (
        <main ref={containerRef} className="auth-login-page flex min-h-[100dvh] w-full bg-[#faf7f1] text-[#1c1815] selection:bg-[#1c1815] selection:text-[#faf7f1] overflow-hidden">

            {/* ── LEFT COLUMN: CREATIVE BENTO GALLERY ── */}
            <section className="relative hidden w-[55%] p-10 lg:flex flex-col justify-center items-center xl:p-14">
                {/* Brand Header Absolute */}
                <div className="absolute top-10 left-10 z-20 flex items-center gap-4">
                    <img src="/brand/curator-mark.svg" alt="" className="h-12 w-12 shadow-xl" />
                    <div className="flex flex-col">
                        <span className="auth-serif text-xl font-bold leading-none tracking-tight text-[#1c1815]">The Curator</span>
                        <span className="mt-1 text-[10px] font-semibold uppercase tracking-[0.2em] text-[#746b62]">Antique Auction House</span>
                    </div>
                </div>

                {/* Bento Grid */}
                <div className="grid grid-cols-12 grid-rows-6 gap-4 w-full h-[80%] max-h-[800px] mt-12">

                    {/* Main Large Image */}
                    <div className="gallery-item col-span-8 row-span-4 rounded-3xl overflow-hidden relative shadow-sm border border-[#1c1815]/5">
                        <img
                            src="https://images.unsplash.com/photo-1561214115-f2f134cc4912?auto=format&fit=crop&w=1400&q=85"
                            alt="The Curator Gallery Collection"
                            className="gallery-image-pan w-full h-[120%] object-cover object-[50%_40%] contrast-[1.05]"
                        />
                        <div className="absolute inset-0 shadow-[inset_0_0_60px_rgba(0,0,0,0.1)] pointer-events-none" />

                        <div className="floating-badge absolute bottom-6 left-6 bg-white/80 backdrop-blur-md border border-white/50 px-5 py-3 shadow-xl rounded-2xl">
                            <span className="block font-bold text-[#1c1815] uppercase tracking-widest text-[9px] mb-1">Triển lãm nổi bật</span>
                            <span className="auth-serif block text-xl text-[#1c1815] leading-none">Nghệ Thuật Đương Đại</span>
                        </div>
                    </div>

                    {/* Top Right Dark Block */}
                    <div className="gallery-item col-span-4 row-span-2 rounded-3xl bg-[#1c1815] flex flex-col items-center justify-center p-6 text-[#faf7f1] shadow-xl relative overflow-hidden">
                        <div className="absolute inset-0 opacity-10 bg-[radial-gradient(circle_at_center,white_0%,transparent_100%)]"></div>
                        <h3 className="auth-serif text-5xl mb-1 tracking-tighter">98</h3>
                        <p className="text-[9px] tracking-[0.2em] uppercase text-[#faf7f1]/60 text-center">Tác phẩm độc bản<br/>đang đấu giá</p>
                    </div>

                    {/* Mid Right Image */}
                    <div className="gallery-item col-span-4 row-span-2 rounded-3xl overflow-hidden shadow-sm border border-[#1c1815]/5">
                        <img
                            src="https://images.unsplash.com/photo-1600573472550-8090b5e0745e?auto=format&fit=crop&q=80"
                            className="gallery-image-pan w-full h-[120%] object-cover"
                            alt="Sculpture"
                        />
                    </div>

                    {/* Bottom Wide Block */}
                    <div className="gallery-item col-span-12 row-span-2 rounded-3xl bg-[#eae5db] p-8 flex items-center justify-between border border-[#1c1815]/5 shadow-inner">
                        <div className="max-w-[60%]">
                            <h4 className="auth-serif text-2xl text-[#1c1815] mb-2">Đặc quyền Sưu tầm</h4>
                            <p className="text-[13px] text-[#746b62] leading-relaxed">
                                Trải nghiệm không gian đấu giá chuyên nghiệp, minh bạch và an toàn dành riêng cho giới mộ điệu.
                            </p>
                        </div>
                        <div className="h-16 w-16 rounded-full border border-[#1c1815]/20 flex items-center justify-center">
                            <ArrowRight className="text-[#1c1815] h-6 w-6" />
                        </div>
                    </div>
                </div>
            </section>

            {/* ── RIGHT COLUMN: EDITORIAL FORM ── */}
            <section className="relative flex w-full flex-col p-6 sm:p-10 lg:w-[45%] lg:p-14 xl:px-[8%] xl:py-16 justify-center bg-white shadow-[-20px_0_40px_rgba(0,0,0,0.02)] z-10">

                {/* Mobile Header (Hidden on Desktop) */}
                <div className="flex items-center justify-between lg:hidden mb-12">
                    <div className="form-element flex items-center gap-3">
                        <img src="/brand/curator-mark.svg" alt="" className="h-10 w-10" />
                        <span className="flex flex-col">
                            <span className="auth-serif text-xl font-bold leading-none">The Curator</span>
                            <span className="mt-1 text-[8px] font-semibold uppercase tracking-[0.18em] text-[#746b62]">Antique Auction House</span>
                        </span>
                    </div>
                </div>

                <div className="absolute top-10 right-10 hidden lg:flex form-element">
                    <Link
                        to="/"
                        className="group flex items-center gap-2 text-xs font-bold uppercase tracking-[0.2em] text-[#746b62] transition-colors hover:text-[#1c1815]"
                    >
                        <ArrowLeft className="h-3 w-3 transition-transform duration-300 group-hover:-translate-x-1" />
                        Trở về trang chủ
                    </Link>
                </div>

                <div className="mx-auto w-full max-w-[420px] flex-col">
                    <div className="form-element">
                        {/* Sans-serif high contrast title */}
                        <h1 className="auth-serif text-[4.5rem] md:text-[5.5rem] font-bold tracking-tighter text-[#1c1815] leading-[0.9]">
                            Đăng nhập
                        </h1>
                        <p className="mt-6 text-[17px] leading-relaxed text-[#746b62]">
                            Chào mừng trở lại. Nhập thông tin tài khoản để truy cập vào bộ sưu tập và các phiên đấu giá.
                        </p>
                    </div>

                    {error && (
                        <div className="form-element mt-6 border-l-4 border-[#1c1815] bg-[#faf7f1] p-4 text-sm text-[#1c1815] shadow-sm">
                            <div className="font-semibold">{error}</div>
                        </div>
                    )}

                    <form onSubmit={handleSubmit} className="mt-10 space-y-8">
                        {/* Input Field */}
                        <div className="group relative form-element">
                            <label htmlFor="username" className="mb-2 block text-xs font-bold uppercase tracking-[0.15em] text-[#1c1815]">
                                Tên tài khoản
                            </label>
                            <div className="flex items-center border-b-2 border-[#d8d1c9] pb-3 transition-colors group-focus-within:border-[#1c1815]">
                                <User className="mr-3 h-5 w-5 text-[#9b938b] group-focus-within:text-[#1c1815]" />
                                <input
                                    id="username"
                                    type="text"
                                    name="username"
                                    required
                                    value={formData.username}
                                    onChange={handleChange}
                                    placeholder="Nhập tên tài khoản"
                                    className="w-full bg-transparent text-base font-semibold text-[#1c1815] placeholder:text-[#9b938b] placeholder:font-normal focus:outline-none"
                                />
                            </div>
                        </div>

                        {/* Password Field */}
                        <div className="group relative form-element">
                            <label htmlFor="password" className="mb-2 block text-xs font-bold uppercase tracking-[0.15em] text-[#1c1815]">
                                Mật khẩu
                            </label>
                            <div className="flex items-center border-b-2 border-[#d8d1c9] pb-3 transition-colors group-focus-within:border-[#1c1815]">
                                <LockKeyhole className="mr-3 h-5 w-5 text-[#9b938b] group-focus-within:text-[#1c1815]" />
                                <input
                                    id="password"
                                    type={showPassword ? 'text' : 'password'}
                                    name="password"
                                    required
                                    value={formData.password}
                                    onChange={handleChange}
                                    placeholder="Nhập mật khẩu"
                                    className="w-full bg-transparent text-base font-semibold text-[#1c1815] placeholder:text-[#9b938b] placeholder:font-normal focus:outline-none"
                                />
                                <button
                                    type="button"
                                    onClick={() => setShowPassword(!showPassword)}
                                    className="ml-2 text-[#9b938b] transition-colors hover:text-[#1c1815]"
                                >
                                    {showPassword ? <EyeOff className="h-5 w-5" /> : <Eye className="h-5 w-5" />}
                                </button>
                            </div>
                        </div>

                        {/* Submit Button */}
                        <div className="pt-6 form-element">
                            <button
                                type="submit"
                                disabled={loading}
                                className="group relative flex w-full items-center justify-center gap-4 bg-[#1c1815] px-8 py-5 text-sm font-bold uppercase tracking-[0.2em] text-[#faf7f1] transition-all duration-300 hover:bg-[#2a241f] hover:shadow-[0_20px_40px_rgba(28,24,21,0.2)] active:scale-[0.98] disabled:cursor-wait disabled:opacity-70 rounded-xl"
                            >
                                <span>{loading ? 'Đang xác thực...' : 'Truy cập Phiên Đấu Giá'}</span>
                                {!loading && <ArrowRight className="h-5 w-5 transition-transform duration-300 group-hover:translate-x-1" />}
                            </button>
                        </div>
                    </form>

                    {/* Social Login */}
                    <div className="form-element mt-10">
                        <div className="relative mb-8">
                            <div className="absolute inset-0 flex items-center">
                                <div className="w-full border-t border-[#e8e3dc]"></div>
                            </div>
                            <div className="relative flex justify-center text-[10px] uppercase tracking-[0.2em] font-bold">
                                <span className="bg-white px-4 text-[#9b938b]">Hoặc tiếp tục với</span>
                            </div>
                        </div>

                        <div className="grid grid-cols-2 gap-4">
                            <button
                                onClick={() => loginWith('google')}
                                type="button"
                                className="flex items-center justify-center gap-3 rounded-xl border border-[#e8e3dc] bg-white px-4 py-4 text-sm font-semibold text-[#1c1815] transition-all duration-300 hover:border-[#1c1815] hover:bg-[#faf7f1]"
                            >
                                <svg className="h-5 w-5" viewBox="0 0 24 24">
                                    <path d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z" fill="#4285F4" />
                                    <path d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z" fill="#34A853" />
                                    <path d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z" fill="#FBBC05" />
                                    <path d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z" fill="#EA4335" />
                                </svg>
                                Google
                            </button>
                            <button
                                onClick={() => loginWith('facebook')}
                                type="button"
                                className="flex items-center justify-center gap-3 rounded-xl border border-[#e8e3dc] bg-white px-4 py-4 text-sm font-semibold text-[#1c1815] transition-all duration-300 hover:border-[#1c1815] hover:bg-[#faf7f1]"
                            >
                                <svg className="h-5 w-5" fill="#1877F2" viewBox="0 0 24 24">
                                    <path d="M24 12.073c0-6.627-5.373-12-12-12s-12 5.373-12 12c0 5.99 4.388 10.954 10.125 11.854v-8.385H7.078v-3.469h3.047V9.43c0-3.007 1.792-4.669 4.533-4.669 1.312 0 2.686.235 2.686.235v2.953H15.83c-1.491 0-1.956.925-1.956 1.874v2.25h3.328l-.532 3.469h-2.796v8.385C19.612 23.027 24 18.062 24 12.073z" />
                                </svg>
                                Facebook
                            </button>
                        </div>
                    </div>

                    <div className="form-element mt-12 flex items-center justify-between border-t border-[#e8e3dc] pt-8 text-sm font-medium text-[#746b62]">
                        <Link to="/register" className="transition-colors hover:text-[#1c1815] hover:underline underline-offset-4">
                            Tạo tài khoản mới
                        </Link>
                        <Link to="/admin/login" className="transition-colors hover:text-[#1c1815]">
                            Dành cho Quản trị viên
                        </Link>
                    </div>
                </div>
            </section>
        </main>
    );
}
