import { HttpInterceptorFn } from '@angular/common/http';
import { environment } from '../../../environments/environment';

/**
 * Interceptor này (dạng HÀM) tự động gắn Bearer Token (lấy từ localStorage)
 * vào header của mọi request gửi đi.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const isLogin = req.url === environment.apiUrl + '/auth/login';
  const isPatientRegistration = req.url === environment.apiUrl + '/auth/register/patient';
  if (isLogin || isPatientRegistration || !req.url.startsWith(environment.apiUrl + '/')) {
    return next(req);
  }
  
  // 1. Lấy token từ localStorage
  // (Sửa key 'token' thành 'healthcare_token' cho khớp với AuthService)
  const token = localStorage.getItem('healthcare_token');

  // 2. Nếu không có token, gửi request gốc
  if (!token) {
    return next(req);
  }

  // 3. Nếu có token, clone request và thêm header
  const clonedReq = req.clone({
    setHeaders: {
      Authorization: `Bearer ${token}`, // Gắn Bearer Token
    },
  });

  // 4. Gửi request đã được clone đi
  return next(clonedReq);
};


