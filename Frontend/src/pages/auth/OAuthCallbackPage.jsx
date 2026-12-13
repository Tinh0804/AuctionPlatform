import { useEffect, useRef } from 'react';
import { useParams, useSearchParams, useNavigate } from 'react-router-dom';
import { toast } from 'react-hot-toast';
import { authApi } from '@/features/auth/api';
import useAuthStore from '@/shared/store/useAuthStore';
import { REFRESH_TOKEN_KEY } from '@/config/constants';
import { getApiErrorMessage } from '@/shared/api/apiHelpers';

const OAuthCallbackPage = () => {
  const { provider } = useParams();
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const setToken = useAuthStore((state) => state.setToken);
  const setUser = useAuthStore((state) => state.setUser);
  const calledRef = useRef(false);

  useEffect(() => {
    const handleCallback = async () => {
      if (calledRef.current) return;
      calledRef.current = true;

      const code = searchParams.get('code');
      const error = searchParams.get('error');

      if (error) {
        toast.error('Đăng nhập thất bại hoặc bị huỷ.');
        navigate('/login', { replace: true });
        return;
      }

      if (!code) {
        toast.error('Mã xác thực không hợp lệ.');
        navigate('/login', { replace: true });
        return;
      }

      try {
        const redirectUri = `${window.location.origin}/oauth2/callback/${provider}`;
        const response = await authApi.oauthLogin({
          code,
          provider,
          redirect_uri: redirectUri,
        });

        if (response?.token) {
          const { token, refreshToken, refresh_token, account } = response;
          const nextRefreshToken = refreshToken || refresh_token;
          setToken(token);
          if (nextRefreshToken) {
            localStorage.setItem(REFRESH_TOKEN_KEY, nextRefreshToken);
          }
          
          // Lấy thông tin user ngay
          try {
            const userInfo = await authApi.getMyInfo();
            if (userInfo) {
              setUser({ ...account, ...userInfo });
            } else {
              setUser(account); // Fallback
            }
          } catch (e) {
            setUser(account); // Fallback
          }

          toast.success('Đăng nhập thành công!');
          navigate('/profile', { replace: true });
        } else {
          toast.error('Lỗi khi đăng nhập bằng bên thứ 3.');
          navigate('/login', { replace: true });
        }
      } catch (err) {
        toast.error(getApiErrorMessage(err, 'Lỗi xác thực. Vui lòng thử lại.'));
        navigate('/login', { replace: true });
      }
    };

    handleCallback();
  }, [provider, searchParams, navigate, setToken, setUser]);

  return (
    <div className="flex h-screen w-screen items-center justify-center bg-gray-50">
      <div className="flex flex-col items-center gap-4">
        <div className="h-10 w-10 animate-spin rounded-full border-4 border-indigo-600 border-t-transparent" />
        <p className="text-gray-600 font-medium">Đang xử lý đăng nhập...</p>
      </div>
    </div>
  );
};

export default OAuthCallbackPage;
