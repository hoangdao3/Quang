import { environment } from '../../../environments/environment';
import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { PageResult } from '../models/page-result';

// ✅ MOVE INTERFACES HERE (from branches.ts)
export interface Branch {
  id: string;
  branchName: string;
  address: string;
  phoneNumber: string;
  createdAt: string;
  updatedAt: string;
  active: boolean;
}

export type CreateBranchDto = Pick<Branch, 'branchName' | 'address' | 'phoneNumber'>;

@Injectable({
  providedIn: 'root'
})
export class BranchService {
  // API base URL
  private apiUrl = environment.apiUrl + '/branches';

  constructor(private http: HttpClient) { }

  /** 1. Lấy tất cả chi nhánh */
  getBranches(): Observable<Branch[]> {
    return this.http.get<Branch[]>(this.apiUrl);
  }

  getPage(page: number, size: number, q = '') {
    return this.http.get<PageResult<Branch>>(this.apiUrl + '/page', { params: { page, size, q } });
  }

  /** 2. Lấy chi tiết một chi nhánh */
  getBranchById(id: string): Observable<Branch> {
    return this.http.get<Branch>(`${this.apiUrl}/${id}`);
  }

  /** 3. Thêm mới chi nhánh (chỉ 3 trường) */
  createBranch(data: CreateBranchDto): Observable<Branch> {
    return this.http.post<Branch>(this.apiUrl, data);
  }

  /** 4. Cập nhật chi nhánh (gửi full object) */
  updateBranch(branch: Branch): Observable<Branch> {
    return this.http.put<Branch>(`${this.apiUrl}/${branch.id}`, branch);
  }
}
